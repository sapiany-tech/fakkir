package com.alsabyani.fakkir.domain

import com.alsabyani.fakkir.data.model.AgeGroup
import com.alsabyani.fakkir.data.model.Difficulty
import com.alsabyani.fakkir.data.model.LifelineType
import com.alsabyani.fakkir.data.model.Question
import com.alsabyani.fakkir.data.model.QuestionCategory
import com.alsabyani.fakkir.data.model.QuestionType

object QuestionEngine {

    /**
     * Evaluates whether a question difficulty is appropriate for the player's age bracket.
     */
    fun isQuestionSuitableForAge(question: Question, ageGroup: AgeGroup): Boolean {
        return when (ageGroup) {
            AgeGroup.KIDS -> question.difficulty == Difficulty.EASY
            AgeGroup.YOUTH -> question.difficulty in setOf(Difficulty.EASY, Difficulty.MEDIUM, Difficulty.HARD)
            AgeGroup.ADULTS -> true
        }
    }

    /**
     * Selects a balanced, diverse set of questions mixing categories while prioritizing
     * unseen questions, respecting the player's age group, and matching the requested difficulty tier.
     */
    fun pickMixedQuestions(
        pool: List<Question>,
        count: Int,
        targetDifficulty: Difficulty?,
        recentlyUsedIds: List<String>,
        allowedCategories: Set<QuestionCategory>? = null,
        ageGroup: AgeGroup? = null
    ): List<Question> {
        if (pool.isEmpty() || count <= 0) return emptyList()

        val ageFiltered = if (ageGroup != null) {
            val strict = pool.filter { isQuestionSuitableForAge(it, ageGroup) }
            if (strict.size >= count) strict
            else when (ageGroup) {
                AgeGroup.KIDS -> pool.filter { it.difficulty in setOf(Difficulty.EASY, Difficulty.MEDIUM) }.ifEmpty { pool }
                AgeGroup.YOUTH -> pool.filter { it.difficulty != Difficulty.LEGENDARY }.ifEmpty { pool }
                AgeGroup.ADULTS -> pool
            }
        } else {
            pool
        }

        val effectiveTarget = when (ageGroup) {
            AgeGroup.KIDS -> Difficulty.EASY
            AgeGroup.YOUTH -> if (targetDifficulty in setOf(Difficulty.EXPERT, Difficulty.LEGENDARY)) Difficulty.HARD else targetDifficulty
            else -> targetDifficulty
        }

        val filtered = if (!allowedCategories.isNullOrEmpty()) {
            ageFiltered.filter { it.category in allowedCategories }.ifEmpty { ageFiltered }
        } else {
            ageFiltered
        }

        val usedRank = recentlyUsedIds.withIndex().associate { (idx, id) -> id to (idx + 1) }

        val ranked = filtered.sortedWith(
            compareBy<Question>(
                { usedRank[it.id] ?: 0 },
                {
                    if (effectiveTarget == null) 0
                    else kotlin.math.abs(it.difficulty.levelWeight - effectiveTarget.levelWeight)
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
            .replace(Regex("[\u064B-\u065F\u0670\u0640]"), "") // Remove tashkeel and tatweel
            .replace('أ', 'ا')
            .replace('إ', 'ا')
            .replace('آ', 'ا')
            .replace('ة', 'ه')
            .replace('ى', 'ي')
            .replace(Regex("\\s+"), " ")
            .lowercase()
    }

    private fun stripDefiniteArticle(normalized: String): String {
        return if (normalized.startsWith("ال") && normalized.length > 3) {
            normalized.removePrefix("ال").trim()
        } else {
            normalized
        }
    }

    fun isAnswerCorrect(question: Question, submitted: String): Boolean {
        val a = normalizeArabicAnswer(submitted)
        val b = normalizeArabicAnswer(question.correctAnswer)
        if (a == b) return true
        return a.isNotEmpty() && stripDefiniteArticle(a) == stripDefiniteArticle(b)
    }

    fun revealFirstLetterHint(correctAnswer: String): String {
        val clean = correctAnswer.trim()
        if (clean.isEmpty()) return ""
        val first = clean.first()
        val masked = clean.drop(1).map { if (it == ' ') ' ' else 'ـ' }.joinToString("")
        return "$first$masked"
    }
}

