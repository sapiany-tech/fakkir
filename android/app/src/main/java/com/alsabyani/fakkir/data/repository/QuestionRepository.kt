package com.alsabyani.fakkir.data.repository

import android.content.Context
import com.alsabyani.fakkir.data.db.FakkirDatabase
import com.alsabyani.fakkir.data.db.QuestionEntity
import com.alsabyani.fakkir.data.db.UsedQuestionEntity
import com.alsabyani.fakkir.data.model.Difficulty
import com.alsabyani.fakkir.data.model.Question
import com.alsabyani.fakkir.data.model.QuestionCategory
import com.alsabyani.fakkir.data.model.QuestionType
import com.alsabyani.fakkir.domain.JsonQuestionValidator
import com.alsabyani.fakkir.domain.QuestionEngine
import com.alsabyani.fakkir.domain.ValidationReport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class QuestionRepository(
    private val context: Context,
    private val db: FakkirDatabase
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val questionDao = db.questionDao()

    fun observeApprovedQuestionCount(): Flow<Int> = questionDao.observeApprovedCount()

    suspend fun ensureSeedLoaded() = withContext(Dispatchers.IO) {
        val raw = context.assets.open("questions_seed.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
        val report = JsonQuestionValidator.validatePack(raw, emptySet(), emptySet())
        if (report.accepted.isEmpty()) return@withContext

        val currentCount = questionDao.getApprovedCount()
        if (currentCount == 0) {
            questionDao.insertAll(report.accepted.map { it.toEntity() })
        } else {
            val existingIds = questionDao.getAllIds().toSet()
            val missing = report.accepted.filter { it.id !in existingIds }
            if (missing.isNotEmpty()) {
                questionDao.insertAll(missing.map { it.toEntity() })
            }
            // Refresh bundled seed types, image keys, text, and choices on app upgrade without wiping progress or custom packs
            report.accepted.forEach { seed ->
                questionDao.updateSeedQuestionMeta(
                    id = seed.id,
                    type = seed.type.name,
                    imageKey = seed.imageKey,
                    text = seed.text,
                    wrongAnswersJson = json.encodeToString(seed.wrongAnswers)
                )
            }
        }
    }

    suspend fun importOfflineJsonPack(rawJson: String): ValidationReport = withContext(Dispatchers.IO) {
        val existingIds = questionDao.getAllIds().toSet()
        val existingTexts = questionDao.getAllTexts().map { QuestionEngine.normalizeArabicAnswer(it) }.toSet()
        val report = JsonQuestionValidator.validatePack(rawJson, existingIds, existingTexts)
        if (report.accepted.isNotEmpty()) {
            questionDao.insertAll(report.accepted.map { it.toEntity() })
        }
        report
    }

    suspend fun loadMixedQuestions(
        count: Int,
        targetDifficulty: Difficulty?,
        allowedCategories: Set<QuestionCategory>? = null,
        ageGroup: com.alsabyani.fakkir.data.model.AgeGroup? = null
    ): List<Question> = withContext(Dispatchers.IO) {
        ensureSeedLoaded()
        val pool = questionDao.getAllApproved().mapNotNull { it.toDomain() }
        val used = questionDao.getUsedQuestionIdsOldestFirst()
        val selected = QuestionEngine.pickMixedQuestions(pool, count, targetDifficulty, used, allowedCategories, ageGroup)
        if (selected.isNotEmpty()) {
            val now = System.currentTimeMillis()
            questionDao.markUsed(selected.mapIndexed { idx, q -> UsedQuestionEntity(q.id, now + idx) })
        }
        selected
    }

    suspend fun getAllApprovedQuestions(): List<Question> = withContext(Dispatchers.IO) {
        ensureSeedLoaded()
        questionDao.getAllApproved().mapNotNull { it.toDomain() }
    }

    suspend fun clearUsedHistory() = withContext(Dispatchers.IO) {
        questionDao.clearUsed()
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
            reviewStatus = reviewStatus
        )
    } catch (_: Exception) {
        null
    }
}
