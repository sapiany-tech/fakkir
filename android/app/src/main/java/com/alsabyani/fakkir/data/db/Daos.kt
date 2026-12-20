package com.alsabyani.fakkir.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface QuestionDao {
    @Query("SELECT COUNT(*) FROM questions WHERE reviewStatus = 'APPROVED'")
    suspend fun getApprovedCount(): Int

    @Query("SELECT COUNT(*) FROM questions WHERE reviewStatus = 'APPROVED'")
    fun observeApprovedCount(): Flow<Int>

    @Query("SELECT id FROM questions")
    suspend fun getAllIds(): List<String>

    @Query("SELECT text FROM questions")
    suspend fun getAllTexts(): List<String>

    @Query("SELECT * FROM questions WHERE reviewStatus = 'APPROVED'")
    suspend fun getAllApproved(): List<QuestionEntity>

    @Query("SELECT * FROM questions WHERE reviewStatus = 'APPROVED' AND category = :category")
    suspend fun getByCategory(category: String): List<QuestionEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(items: List<QuestionEntity>): List<Long>

    @Query("UPDATE questions SET imageKey = :imageKey, text = :text WHERE id = :id")
    suspend fun updateSeedVisuals(id: String, imageKey: String?, text: String)

    @Query("UPDATE questions SET type = :type, imageKey = :imageKey, text = :text, wrongAnswersJson = :wrongAnswersJson WHERE id = :id")
    suspend fun updateSeedQuestionMeta(
        id: String,
        type: String,
        imageKey: String?,
        text: String,
        wrongAnswersJson: String
    )

    @Query("SELECT questionId FROM used_questions ORDER BY lastUsedAt ASC")
    suspend fun getUsedQuestionIdsOldestFirst(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun markUsed(items: List<UsedQuestionEntity>)

    @Query("DELETE FROM used_questions")
    suspend fun clearUsed()
}

@Dao
interface StageProgressDao {
    @Query("SELECT * FROM stage_progress ORDER BY stageNumber ASC")
    fun observeAll(): Flow<List<StageProgressEntity>>

    @Query("SELECT * FROM stage_progress WHERE stageNumber = :stageNumber LIMIT 1")
    suspend fun getByStage(stageNumber: Int): StageProgressEntity?

    @Query("SELECT COUNT(*) FROM stage_progress WHERE completed = 1")
    fun observeCompletedCount(): Flow<Int>

    @Query("SELECT COALESCE(SUM(stars), 0) FROM stage_progress")
    suspend fun getTotalStars(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: StageProgressEntity)

    @Query("DELETE FROM stage_progress")
    suspend fun clearAll()
}

@Dao
interface ProfileDao {
    @Query("SELECT * FROM player_profile WHERE id = 1")
    fun observeProfile(): Flow<PlayerProfileEntity?>

    @Query("SELECT * FROM player_profile WHERE id = 1")
    suspend fun getProfile(): PlayerProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(profile: PlayerProfileEntity)

    @Query("DELETE FROM player_profile")
    suspend fun clear()
}

@Dao
interface AchievementDao {
    @Query("SELECT * FROM achievements")
    fun observeAll(): Flow<List<AchievementEntity>>

    @Query("SELECT * FROM achievements WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): AchievementEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: AchievementEntity)

    @Query("DELETE FROM achievements")
    suspend fun clearAll()
}

@Dao
interface MatchHistoryDao {
    @Query("SELECT * FROM match_history ORDER BY playedAt DESC LIMIT 50")
    fun observeRecent(): Flow<List<MatchHistoryEntity>>

    @Insert
    suspend fun insert(entry: MatchHistoryEntity)

    @Query("DELETE FROM match_history")
    suspend fun clearAll()
}
