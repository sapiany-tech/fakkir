package com.alsabyani.fakkir.domain

import com.alsabyani.fakkir.data.model.Difficulty
import com.alsabyani.fakkir.data.model.LifelineType
import com.alsabyani.fakkir.data.model.Question
import com.alsabyani.fakkir.data.model.QuestionCategory
import com.alsabyani.fakkir.data.model.QuestionType

object QuestionEngine {

    /**
     * Selects a balanced, diverse set of questions mixing categories while prioritizing
     * unseen questions and matching the requested difficulty tier.
     */
    fun pickMixedQuestions(
        pool: List<Question>,
        count: Int,
        targetDifficulty: Difficulty?,
        recentlyUsedIds: List<String>,
        allowedCategories: Set<QuestionCategory>? = null
    ): List<Question> {
        if (pool.isEmpty() || count <= 0) return emptyList()

        val filtered = if (!allowedCategories.isNullOrEmpty()) {
            pool.filter { it.category in allowedCategories }.ifEmpty { pool }
        } else {
            pool
        }

        val usedRank = recentlyUsedIds.withIndex().associate { (idx, id) -> id to (idx + 1) }

        val ranked = filtered.sortedWith(
            compareBy<Question>(
                { usedRank[it.id] ?: 0 },
                {
                    if (targetDifficulty == null) 0
                    else kotlin.math.abs(it.difficulty.levelWeight - targetDifficulty.levelWeight)
                }
            ).thenBy { kotlin.random.Random.nextInt() }
        )

        val picked = mutableListOf<Question>()
        val usedCats = mutableSetOf<QuestionCategory>()

        // Pass 1: maximize category diversity inside a single stage
        for (q in ranked) {
            if (picked.size >= count) break
            if (q.category !in usedCats) {
                picked.add(q)
                usedCats.add(q.category)
            }
        }

        // Pass 2: fill remaining slots if count exceeds distinct categories available
        if (picked.size < count) {
            val pickedIds = picked.map { it.id }.toMutableSet()
            for (q in ranked) {
                if (picked.size >= count) break
                if (pickedIds.add(q.id)) {
                    picked.add(q)
                }
            }
        }

        return picked
    }

    fun isLifelineAllowed(lifeline: LifelineType, question: Question): Boolean {
        return when (lifeline) {
            LifelineType.REMOVE_TWO -> question.type.supportsChoices && question.wrongAnswers.size >= 2
            LifelineType.HINT -> !question.hint.isNullOrBlank()
            LifelineType.EXTRA_TIME -> true
            LifelineType.SECOND_CHANCE -> question.type.supportsChoices && question.type != QuestionType.TRUE_FALSE
            LifelineType.REVEAL_LETTER -> question.type.supportsRevealLetter && question.correctAnswer.trim().length >= 2
        }
    }

    fun normalizeArabicAnswer(input: String): String {
        return input.trim()
            .replace(Regex("[\u064B-\u065F\u0670]"), "") // Remove tashkeel
            .replace('أ', 'ا')
            .replace('إ', 'ا')
            .replace('آ', 'ا')
            .replace('ة', 'ه')
            .replace('ى', 'ي')
            .replace(Regex("\\s+"), " ")
            .lowercase()
    }

    fun isAnswerCorrect(question: Question, submitted: String): Boolean {
        return normalizeArabicAnswer(submitted) == normalizeArabicAnswer(question.correctAnswer)
    }

    fun revealFirstLetterHint(correctAnswer: String): String {
        val clean = correctAnswer.trim()
        if (clean.isEmpty()) return ""
        val first = clean.first()
        val masked = clean.drop(1).map { if (it == ' ') ' ' else 'ـ' }.joinToString("")
        return "$first$masked"
    }
}
