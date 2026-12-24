package com.alsabyani.fakkir.domain

import com.alsabyani.fakkir.data.model.Question
import kotlinx.serialization.json.Json

data class ValidationReport(
    val accepted: List<Question>,
    val rejectedCount: Int,
    val duplicateCount: Int,
    val errors: List<String>
)

object JsonQuestionValidator {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = false
    }

    private const val MAX_FILE_BYTES = 8 * 1024 * 1024
    private const val MAX_TEXT_LENGTH = 500
    private const val MAX_ANSWER_LENGTH = 160

    /**
     * Strictly parses and validates an offline JSON question pack.
     * Never executes any embedded code; enforces unique IDs, unique texts, complete fields,
     * and safe string limits.
     */
    fun validatePack(
        rawJson: String,
        existingIds: Set<String>,
        existingNormalizedTexts: Set<String>
    ): ValidationReport {
        if (rawJson.toByteArray(Charsets.UTF_8).size > MAX_FILE_BYTES) {
            return ValidationReport(emptyList(), 0, 0, listOf("حجم الملف يتجاوز الحد المسموح (8 ميجابايت)."))
        }

        val parsed = try {
            json.decodeFromString<List<Question>>(rawJson)
        } catch (e: Exception) {
            return ValidationReport(emptyList(), 0, 0, listOf("صيغة JSON غير صالحة: ${e.message?.take(120)}"))
        }

        val seenIds = existingIds.toMutableSet()
        val seenTexts = existingNormalizedTexts.toMutableSet()
        val accepted = mutableListOf<Question>()
        val errors = mutableListOf<String>()
        var rejected = 0
        var duplicates = 0

        parsed.forEachIndexed { idx, q ->
            val cleanId = q.id.trim()
            val cleanText = q.text.trim()
            val normText = QuestionEngine.normalizeQuestionText(cleanText)
            val cleanCorrect = q.correctAnswer.trim()

            when {
                cleanId.isEmpty() || cleanId.length > 48 -> {
                    rejected++
                    errors.add("السؤال #${idx + 1}: معرّف غير صالح.")
                }
                cleanText.length < 5 || cleanText.length > MAX_TEXT_LENGTH -> {
                    rejected++
                    errors.add("السؤال $cleanId: طول نص السؤال غير مناسب.")
                }
                cleanCorrect.isEmpty() || cleanCorrect.length > MAX_ANSWER_LENGTH -> {
                    rejected++
                    errors.add("السؤال $cleanId: الإجابة الصحيحة فارغة أو طويلة جداً.")
                }
                q.wrongAnswers.isEmpty() && q.type.supportsChoices && !q.hasValidWordMatchPayload() && !q.hasValidCrosswordPayload() -> {
                    rejected++
                    errors.add("السؤال $cleanId: ينقصه خيارات خاطئة.")
                }
                cleanId in seenIds || normText in seenTexts -> {
                    duplicates++
                    System.err.println("[FAKKIR][VALIDATOR] Duplicate skipped id='$cleanId' text='${cleanText.take(60)}'")
                }
                q.reviewStatus != "APPROVED" -> {
                    rejected++
                    errors.add("السؤال $cleanId: لم يتم اعتماده بعد (${q.reviewStatus}).")
                }
                else -> {
                    seenIds.add(cleanId)
                    seenTexts.add(normText)
                    accepted.add(
                        q.copy(
                            id = cleanId,
                            text = cleanText,
                            correctAnswer = cleanCorrect,
                            wrongAnswers = q.wrongAnswers.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
                        )
                    )
                }
            }
        }

        return ValidationReport(
            accepted = accepted,
            rejectedCount = rejected,
            duplicateCount = duplicates,
            errors = errors.take(10)
        )
    }
}
