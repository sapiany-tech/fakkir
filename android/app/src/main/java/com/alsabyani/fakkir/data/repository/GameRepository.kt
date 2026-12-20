package com.alsabyani.fakkir.data.repository

import com.alsabyani.fakkir.data.db.AchievementEntity
import com.alsabyani.fakkir.data.db.FakkirDatabase
import com.alsabyani.fakkir.data.db.MatchHistoryEntity
import com.alsabyani.fakkir.data.db.PlayerProfileEntity
import com.alsabyani.fakkir.data.db.StageProgressEntity
import com.alsabyani.fakkir.data.model.AchievementItem
import com.alsabyani.fakkir.data.model.AvatarOption
import com.alsabyani.fakkir.domain.StageEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class GameRepository(
    private val db: FakkirDatabase
) {
    private val profileDao = db.profileDao()
    private val stageDao = db.stageProgressDao()
    private val achievementDao = db.achievementDao()
    private val historyDao = db.matchHistoryDao()

    val profileFlow: Flow<PlayerProfileEntity> = profileDao.observeProfile().map { it ?: PlayerProfileEntity() }
    val stageProgressFlow: Flow<Map<Int, StageProgressEntity>> = stageDao.observeAll().map { list ->
        list.associateBy { it.stageNumber }
    }
    val completedStageCountFlow: Flow<Int> = stageDao.observeCompletedCount()
    val historyFlow: Flow<List<MatchHistoryEntity>> = historyDao.observeRecent()

    val achievementsFlow: Flow<List<AchievementItem>> = combine(
        profileFlow,
        completedStageCountFlow,
        achievementDao.observeAll()
    ) { profile, completedStages, stored ->
        val storedMap = stored.associateBy { it.id }
        buildAchievementDefinitions(profile, completedStages).map { def ->
            val saved = storedMap[def.id]
            val unlocked = def.current >= def.target || saved?.unlocked == true
            def.copy(
                unlocked = unlocked,
                claimed = saved?.claimed == true
            )
        }
    }

    suspend fun ensureProfileExists(): PlayerProfileEntity = withContext(Dispatchers.IO) {
        profileDao.getProfile() ?: PlayerProfileEntity().also { profileDao.upsert(it) }
    }

    suspend fun spendCoins(amount: Int): Boolean = withContext(Dispatchers.IO) {
        val current = ensureProfileExists()
        if (current.coins < amount) return@withContext false
        profileDao.upsert(current.copy(coins = current.coins - amount))
        true
    }

    suspend fun addCoinsAndXp(coinsDelta: Int, xpDelta: Int) = withContext(Dispatchers.IO) {
        val current = ensureProfileExists()
        val newXp = (current.xp + xpDelta).coerceAtLeast(0)
        val newLevel = 1 + (newXp / 250)
        profileDao.upsert(
            current.copy(
                coins = (current.coins + coinsDelta).coerceAtLeast(0),
                xp = newXp,
                level = newLevel
            )
        )
    }

    suspend fun recordStageCompletion(
        stageNumber: Int,
        score: Int,
        correctCount: Int,
        wrongCount: Int,
        totalQuestions: Int,
        bestStreakInRun: Int
    ): Int = withContext(Dispatchers.IO) {
        val profile = ensureProfileExists()
        val existing = stageDao.getByStage(stageNumber)
        val earnedStars = StageEngine.starsForAccuracy(correctCount, totalQuestions)
        val passed = earnedStars >= 1
        val bestStars = maxOf(existing?.stars ?: 0, earnedStars)
        val bestScore = maxOf(existing?.bestScore ?: 0, score)
        val now = System.currentTimeMillis()

        stageDao.upsert(
            StageProgressEntity(
                stageNumber = stageNumber,
                completed = (existing?.completed == true) || passed,
                stars = bestStars,
                bestScore = bestScore,
                attempts = (existing?.attempts ?: 0) + 1,
                completedAt = now
            )
        )

        val totalStars = stageDao.getTotalStars()
        val nextUnlocked = if (passed && stageNumber >= profile.highestUnlockedStage) {
            (stageNumber + 1).coerceAtMost(StageEngine.MAX_EXPANDABLE_STAGES)
        } else {
            profile.highestUnlockedStage
        }

        val nextStage = if (passed) nextUnlocked else profile.currentStage
        val milestoneBonus = if (passed && StageEngine.isMajorMilestoneStage(stageNumber) && existing?.completed != true) 500
        else if (passed && StageEngine.isMilestoneStage(stageNumber) && existing?.completed != true) 250
        else 0

        val coinReward = if (passed) (earnedStars * 25 + 30 + milestoneBonus) else 10
        val xpReward = if (passed) (correctCount * 35 + earnedStars * 20) else correctCount * 10
        val newXp = profile.xp + xpReward

        profileDao.upsert(
            profile.copy(
                xp = newXp,
                level = 1 + (newXp / 250),
                coins = profile.coins + coinReward,
                totalStars = totalStars,
                currentStage = nextStage,
                highestUnlockedStage = nextUnlocked,
                correctAnswers = profile.correctAnswers + correctCount,
                wrongAnswers = profile.wrongAnswers + wrongCount,
                bestStreak = maxOf(profile.bestStreak, bestStreakInRun),
                activeTitle = titleForLevel(1 + (newXp / 250))
            )
        )

        historyDao.insert(MatchHistoryEntity(mode = "STAGE_$stageNumber", score = score, opponentScore = null, won = passed, playedAt = now))
        earnedStars
    }

    suspend fun recordMatchResult(
        mode: String,
        score: Int,
        opponentScore: Int?,
        won: Boolean,
        correctCount: Int,
        wrongCount: Int,
        bestStreakInRun: Int,
        isLegendaryAi: Boolean = false
    ) = withContext(Dispatchers.IO) {
        val profile = ensureProfileExists()
        val coinReward = if (won) 90 else 25
        val xpReward = if (won) 120 else 40
        val newXp = profile.xp + xpReward

        profileDao.upsert(
            profile.copy(
                xp = newXp,
                level = 1 + (newXp / 250),
                coins = profile.coins + coinReward,
                correctAnswers = profile.correctAnswers + correctCount,
                wrongAnswers = profile.wrongAnswers + wrongCount,
                bestStreak = maxOf(profile.bestStreak, bestStreakInRun),
                survivalBest = if (mode == "SURVIVAL") maxOf(profile.survivalBest, correctCount) else profile.survivalBest,
                minuteBest = if (mode == "MINUTE_CHALLENGE") maxOf(profile.minuteBest, score) else profile.minuteBest,
                aiWins = if (mode == "VS_AI" && won) profile.aiWins + 1 else profile.aiWins,
                aiLegendaryWins = if (mode == "VS_AI" && won && isLegendaryAi) profile.aiLegendaryWins + 1 else profile.aiLegendaryWins,
                multiplayerWins = if (mode == "HOTSPOT" && won) profile.multiplayerWins + 1 else profile.multiplayerWins,
                activeTitle = titleForLevel(1 + (newXp / 250))
            )
        )

        historyDao.insert(
            MatchHistoryEntity(
                mode = mode,
                score = score,
                opponentScore = opponentScore,
                won = won,
                playedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun claimAchievement(achievement: AchievementItem): Boolean = withContext(Dispatchers.IO) {
        if (!achievement.unlocked || achievement.claimed) return@withContext false
        achievementDao.upsert(
            AchievementEntity(
                id = achievement.id,
                unlocked = true,
                claimed = true,
                unlockedAt = System.currentTimeMillis()
            )
        )
        addCoinsAndXp(achievement.rewardCoins, achievement.rewardCoins)
        true
    }

    suspend fun updatePlayerName(name: String) = withContext(Dispatchers.IO) {
        val clean = name.trim().take(24).ifEmpty { "بطل فَكِّر" }
        val profile = ensureProfileExists()
        profileDao.upsert(profile.copy(playerName = clean))
    }

    suspend fun selectOrUnlockAvatar(avatar: AvatarOption): Boolean = withContext(Dispatchers.IO) {
        val profile = ensureProfileExists()
        val unlocked = profile.unlockedAvatarsCsv.split(',').filter { it.isNotBlank() }.toMutableSet()
        if (avatar.id in unlocked) {
            profileDao.upsert(profile.copy(avatarId = avatar.id))
            return@withContext true
        }
        if (profile.coins < avatar.unlockCost) return@withContext false
        unlocked.add(avatar.id)
        profileDao.upsert(
            profile.copy(
                coins = profile.coins - avatar.unlockCost,
                avatarId = avatar.id,
                unlockedAvatarsCsv = unlocked.joinToString(",")
            )
        )
        true
    }

    suspend fun clearAllPlayerData() = withContext(Dispatchers.IO) {
        stageDao.clearAll()
        achievementDao.clearAll()
        historyDao.clearAll()
        profileDao.clear()
        db.questionDao().clearUsed()
        profileDao.upsert(PlayerProfileEntity())
    }

    private fun titleForLevel(level: Int): String = when {
        level >= 25 -> "أسطورة العقول"
        level >= 15 -> "حكيم المعرفة"
        level >= 8 -> "باحث متمكّن"
        level >= 4 -> "مفكّر صاعد"
        else -> "مبتدئ المعرفة"
    }

    private fun buildAchievementDefinitions(profile: PlayerProfileEntity, completedStages: Int): List<AchievementItem> {
        return listOf(
            AchievementItem("first_win", "أول انتصار", "أنهِ أول مرحلة أو تحدٍّ بنجاح", 1, maxOf(completedStages, profile.aiWins + profile.multiplayerWins), 100, false, false),
            AchievementItem("stage_10", "10 مراحل", "اجتز 10 مراحل في رحلة المغامرة", 10, completedStages, 180, false, false),
            AchievementItem("stage_50", "50 مرحلة", "اجتز 50 مرحلة وافتح محطة المكافآت", 50, completedStages, 350, false, false),
            AchievementItem("stage_100", "100 مرحلة", "اجتز 100 مرحلة كاملة", 100, completedStages, 600, false, false),
            AchievementItem("stage_500", "500 مرحلة", "اجتز نصف الطريق نحو القمة", 500, completedStages, 1200, false, false),
            AchievementItem("stage_1000", "1000 مرحلة", "أتمّ رحلة الألف مرحلة الأسطورية", 1000, completedStages, 2500, false, false),
            AchievementItem("correct_100", "100 إجابة صحيحة", "أجب إجابة صحيحة على 100 سؤال", 100, profile.correctAnswers, 300, false, false),
            AchievementItem("streak_10", "سلسلة إجابات", "حقّق سلسلة من 10 إجابات صحيحة متتالية", 10, profile.bestStreak, 250, false, false),
            AchievementItem("ai_legend", "قاهر الأسطورة", "اهزم الكمبيوتر على المستوى الأسطوري", 1, profile.aiLegendaryWins, 500, false, false),
            AchievementItem("friend_win", "بطل المواجهة", "فز في تحدي الأصدقاء عبر Hotspot", 1, profile.multiplayerWins, 300, false, false)
        )
    }
}
