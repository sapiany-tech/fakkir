package com.alsabyani.fakkir.data.repository

import android.content.Context
import com.alsabyani.fakkir.data.db.FakkirDatabase
import com.alsabyani.fakkir.data.db.QuestionEntity
import com.alsabyani.fakkir.data.db.UsedQuestionEntity
import com.alsabyani.fakkir.data.model.AgeGroup
import com.alsabyani.fakkir.data.model.Difficulty
import com.alsabyani.fakkir.data.model.Question
import com.alsabyani.fakkir.data.model.QuestionCategory
import com.alsabyani.fakkir.data.model.QuestionPayload
import com.alsabyani.fakkir.data.model.QuestionType
import com.alsabyani.fakkir.data.prefs.SettingsDataStore
import com.alsabyani.fakkir.domain.JsonQuestionValidator
import com.alsabyani.fakkir.domain.QuestionEngine
import com.alsabyani.fakkir.domain.QuestionSelectionResult
import com.alsabyani.fakkir.domain.ValidationReport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.concurrent.ConcurrentHashMap

class QuestionRepository(
    private val context: Context,
    private val db: FakkirDatabase,
    private val settingsStore: SettingsDataStore? = null
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val questionDao = db.questionDao()

    // Keeps ageGroup & rich interactive puzzle payloads accessible without breaking Room DB schema v1
    private val metadataCache = ConcurrentHashMap<String, Pair<String?, QuestionPayload?>>()

    // Preserves the exact interleaved 1..1000 stage sequence for guaranteed zero-repeat 1-item stages
    @Volatile
    private var orderedStageBank: List<Question> = emptyList()

    fun observeApprovedQuestionCount(): Flow<Int> = questionDao.observeApprovedCount()

    suspend fun ensureSeedLoaded() = withContext(Dispatchers.IO) {
        if (orderedStageBank.isNotEmpty() && questionDao.getApprovedCount() >= orderedStageBank.size) {
            return@withContext
        }

        val combinedRaw = mutableListOf<Question>()
        val unifiedRaw = runCatching {
            context.assets.open("stages_1000.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
        }.getOrNull()

        if (!unifiedRaw.isNullOrBlank()) {
            val report = JsonQuestionValidator.validatePack(unifiedRaw, emptySet(), emptySet())
            combinedRaw.addAll(report.accepted)
        } else {
            val assetFiles = listOf("questions_seed.json", "puzzles_expanded.json")
            for (fileName in assetFiles) {
                val raw = runCatching {
                    context.assets.open(fileName).bufferedReader(Charsets.UTF_8).use { it.readText() }
                }.getOrNull() ?: continue
                val report = JsonQuestionValidator.validatePack(raw, emptySet(), emptySet())
                combinedRaw.addAll(report.accepted)
            }
        }

        if (combinedRaw.isEmpty()) return@withContext

        // Automatic bank-wide deduplication (ID + normalized Arabic text) with warning logs
        val deduped = QuestionEngine.deduplicateQuestionBank(combinedRaw)
        if (deduped.duplicateCount > 0) {
            System.err.println(
                "[FAKKIR][BANK] Removed ${deduped.duplicateCount} duplicate entries across bundled assets: ${deduped.removedDuplicateIds.joinToString()}"
            )
        }

        val accepted = deduped.uniqueQuestions
        accepted.forEach { seed ->
            metadataCache[seed.id] = seed.ageGroup to seed.payload
        }
        orderedStageBank = accepted

        val currentCount = questionDao.getApprovedCount()
        if (currentCount == 0) {
            questionDao.insertAll(accepted.map { it.toEntity() })
        } else {
            val existingById = questionDao.getAllApproved().associateBy { it.id }
            val missing = accepted.filter { it.id !in existingById }
            if (missing.isNotEmpty()) {
                questionDao.insertAll(missing.map { it.toEntity() })
            }
            // Refresh only rows whose type, image key, prompt, or choices actually changed
            accepted.forEach { seed ->
                val prev = existingById[seed.id] ?: return@forEach
                val newWrongJson = json.encodeToString(seed.wrongAnswers)
                if (
                    prev.type != seed.type.name ||
                    prev.imageKey != seed.imageKey ||
                    prev.text != seed.text ||
                    prev.wrongAnswersJson != newWrongJson
                ) {
                    questionDao.updateSeedQuestionMeta(
                        id = seed.id,
                        type = seed.type.name,
                        imageKey = seed.imageKey,
                        text = seed.text,
                        wrongAnswersJson = newWrongJson
                    )
                }
            }
        }
    }

    suspend fun loadChallengeForStage(stageNumber: Int): QuestionSelectionResult = withContext(Dispatchers.IO) {
        ensureSeedLoaded()
        val bank = orderedStageBank
        if (bank.isNotEmpty()) {
            val idx = ((stageNumber.coerceAtLeast(1) - 1) % bank.size)
            val challenge = bank[idx]
            val now = System.currentTimeMillis()
            questionDao.markUsed(listOf(UsedQuestionEntity(challenge.id, now)))
            val normText = QuestionEngine.normalizeQuestionText(challenge.text)
            if (normText.isNotEmpty()) {
                runCatching { settingsStore?.addUsedNormalizedTexts(setOf(normText)) }
            }
            val notice = if (stageNumber > bank.size) QuestionEngine.BANK_EXHAUSTED_NOTICE_AR else null
            return@withContext QuestionSelectionResult(
                questions = listOf(challenge),
                bankExhausted = stageNumber > bank.size,
                exhaustedNoticeAr = notice,
                resetUsedHistory = false
            )
        }
        loadMixedQuestionsWithStatus(
            count = 1,
            targetDifficulty = null,
            allowInteractivePuzzles = true
        )
    }

    suspend fun importOfflineJsonPack(rawJson: String): ValidationReport = withContext(Dispatchers.IO) {
        val existingIds = questionDao.getAllIds().toSet()
        val existingTexts = questionDao.getAllTexts().map { QuestionEngine.normalizeQuestionText(it) }.toSet()
        val report = JsonQuestionValidator.validatePack(rawJson, existingIds, existingTexts)
        if (report.accepted.isNotEmpty()) {
            report.accepted.forEach { q ->
                metadataCache[q.id] = q.ageGroup to q.payload
            }
            questionDao.insertAll(report.accepted.map { it.toEntity() })
        }
        report
    }

    suspend fun loadMixedQuestionsWithStatus(
        count: Int,
        targetDifficulty: Difficulty?,
        allowedCategories: Set<QuestionCategory>? = null,
        ageGroup: AgeGroup? = null,
        allowInteractivePuzzles: Boolean = true
    ): QuestionSelectionResult = withContext(Dispatchers.IO) {
        ensureSeedLoaded()
        val pool = questionDao.getAllApproved().mapNotNull { it.toDomain() }
        val usedIds = questionDao.getUsedQuestionIdsOldestFirst()
        val usedNorms = runCatching { settingsStore?.usedNormalizedTextsFlow?.first() }.getOrNull().orEmpty()

        val result = QuestionEngine.pickQuestionsWithExhaustion(
            pool = pool,
            count = count,
            targetDifficulty = targetDifficulty,
            recentlyUsedIds = usedIds,
            recentlyUsedNormalizedTexts = usedNorms,
            allowedCategories = allowedCategories,
            ageGroup = ageGroup,
            allowInteractivePuzzles = allowInteractivePuzzles
        )

        if (result.resetUsedHistory) {
            questionDao.clearUsed()
            runCatching { settingsStore?.clearUsedNormalizedTexts() }
        }

        if (result.questions.isNotEmpty()) {
            val now = System.currentTimeMillis()
            questionDao.markUsed(result.questions.mapIndexed { idx, q -> UsedQuestionEntity(q.id, now + idx) })
            val newNorms = result.questions
                .map { QuestionEngine.normalizeQuestionText(it.text) }
                .filter { it.isNotEmpty() }
                .toSet()
            runCatching { settingsStore?.addUsedNormalizedTexts(newNorms) }
        }
        result
    }

    suspend fun loadMixedQuestions(
        count: Int,
        targetDifficulty: Difficulty?,
        allowedCategories: Set<QuestionCategory>? = null,
        ageGroup: AgeGroup? = null,
        allowInteractivePuzzles: Boolean = true
    ): List<Question> = loadMixedQuestionsWithStatus(
        count = count,
        targetDifficulty = targetDifficulty,
        allowedCategories = allowedCategories,
        ageGroup = ageGroup,
        allowInteractivePuzzles = allowInteractivePuzzles
    ).questions

    suspend fun getAllApprovedQuestions(): List<Question> = withContext(Dispatchers.IO) {
        ensureSeedLoaded()
        if (orderedStageBank.isNotEmpty()) orderedStageBank
        else questionDao.getAllApproved().mapNotNull { it.toDomain() }
    }

    suspend fun getUsedHistoryCount(): Int = withContext(Dispatchers.IO) {
        questionDao.getUsedQuestionIdsOldestFirst().size
    }

    suspend fun clearUsedHistory() = withContext(Dispatchers.IO) {
        questionDao.clearUsed()
        runCatching { settingsStore?.clearUsedNormalizedTexts() }
    }

    private fun Question.toEntity(): QuestionEntity = QuestionEntity(
        id = id,
        text = text,
        category = category.name,
        type = type.name,
        difficulty = difficulty.name,
        correctAnswer = correctAnswer,
        wrongAnswersJson = json.encodeToString(wrongAnswers),
        hint = hint,
        explanation = explanation,
        source = source,
        imageKey = imageKey,
        reviewStatus = reviewStatus
    )

    private fun QuestionEntity.toDomain(): Question? = try {
        val meta = metadataCache[id]
        Question(
            id = id,
            text = text,
            category = QuestionCategory.valueOf(category),
            type = QuestionType.valueOf(type),
            difficulty = Difficulty.valueOf(difficulty),
            correctAnswer = correctAnswer,
            wrongAnswers = json.decodeFromString<List<String>>(wrongAnswersJson),
            hint = hint,
            explanation = explanation,
            source = source,
            imageKey = imageKey,
            reviewStatus = reviewStatus,
            ageGroup = meta?.first,
            payload = meta?.second
        )
    } catch (_: Exception) {
        null
    }
}
