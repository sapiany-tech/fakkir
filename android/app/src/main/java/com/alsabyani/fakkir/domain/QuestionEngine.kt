package com.alsabyani.fakkir.domain

import com.alsabyani.fakkir.data.model.AgeGroup
import com.alsabyani.fakkir.data.model.Difficulty
import com.alsabyani.fakkir.data.model.LifelineType
import com.alsabyani.fakkir.data.model.Question
import com.alsabyani.fakkir.data.model.QuestionCategory
import com.alsabyani.fakkir.data.model.QuestionType

data class DeduplicationResult(
    val uniqueQuestions: List<Question>,
    val removedDuplicateIds: List<String>
) {
    val duplicateCount: Int get() = removedDuplicateIds.size
}

data class QuestionSelectionResult(
    val questions: List<Question>,
    val bankExhausted: Boolean = false,
    val exhaustedNoticeAr: String? = null,
    val resetUsedHistory: Boolean = false
)

object QuestionEngine {

    const val BANK_EXHAUSTED_NOTICE_AR =
        "أكملت جميع الأسئلة والألغاز المتاحة دون تكرار! تم فتح البنك من جديد لمتابعة التحدي."

    /**
     * Evaluates whether a question is appropriate for the player's age bracket.
     * Respects explicit `ageGroup` metadata on expanded questions/puzzles when provided.
     */
    fun isQuestionSuitableForAge(question: Question, ageGroup: AgeGroup): Boolean {
        val explicit = question.ageGroup?.trim()?.uppercase()
        if (!explicit.isNullOrEmpty() && explicit != "ALL") {
            return when (ageGroup) {
                AgeGroup.KIDS -> explicit == "KIDS"
                AgeGroup.YOUTH -> explicit == "KIDS" || explicit == "YOUTH"
                AgeGroup.ADULTS -> true
            }
        }
        return when (ageGroup) {
            AgeGroup.KIDS -> question.difficulty == Difficulty.EASY
            AgeGroup.YOUTH -> question.difficulty in setOf(Difficulty.EASY, Difficulty.MEDIUM, Difficulty.HARD)
            AgeGroup.ADULTS -> true
        }
    }

    /**
     * Removes punctuation, tashkeel, tatweel, extra spaces, and unifies Arabic letters
     * so rephrased or lightly formatted duplicate questions are caught reliably.
     */
    fun normalizeQuestionText(input: String): String {
        return input.trim()
            .replace(Regex("[\u064B-\u065F\u0670\u0640]"), "") // Remove tashkeel and tatweel
            .replace('أ', 'ا')
            .replace('إ', 'ا')
            .replace('آ', 'ا')
            .replace('ة', 'ه')
            .replace('ى', 'ي')
            .replace(Regex("[^\\p{L}\\p{N}\\s]"), " ") // Remove punctuation (Arabic & Latin)
            .replace(Regex("\\s+"), " ")
            .trim()
            .lowercase()
    }

    /**
     * Automatically strips internal duplicate IDs or normalized texts when loading/building the bank,
     * printing a clear warning so maintainers notice immediately.
     */
    fun deduplicateQuestionBank(pool: List<Question>): DeduplicationResult {
        val seenIds = mutableSetOf<String>()
        val seenTexts = mutableSetOf<String>()
        val unique = mutableListOf<Question>()
        val removed = mutableListOf<String>()

        for (q in pool) {
            val cleanId = q.id.trim()
            val normText = normalizeQuestionText(q.text)
            if (cleanId.isEmpty() || cleanId in seenIds || (normText.isNotEmpty() && normText in seenTexts)) {
                removed.add(cleanId.ifEmpty { "<empty-id>" })
                System.err.println("[FAKKIR][DEDUP] Removed duplicate question id='$cleanId' text='${q.text.take(60)}'")
            } else {
                seenIds.add(cleanId)
                if (normText.isNotEmpty()) seenTexts.add(normText)
                unique.add(q)
            }
        }
        return DeduplicationResult(unique, removed)
    }

    /**
     * Unified anti-repeat selector:
     * 1. Excludes every question whose `id` OR `normalizedText` has already been shown.
     * 2. Prefers matching age group + allowed categories + target difficulty.
     * 3. If strict unseen pool is insufficient, borrows unseen questions from alternative categories/levels.
     * 4. Only repeats once the ENTIRE eligible question bank is exhausted, returning a clear notice.
     */
    fun pickQuestionsWithExhaustion(
        pool: List<Question>,
        count: Int,
        targetDifficulty: Difficulty?,
        recentlyUsedIds: List<String>,
        recentlyUsedNormalizedTexts: Set<String> = emptySet(),
        allowedCategories: Set<QuestionCategory>? = null,
        ageGroup: AgeGroup? = null,
        allowInteractivePuzzles: Boolean = true
    ): QuestionSelectionResult {
        if (pool.isEmpty() || count <= 0) return QuestionSelectionResult(emptyList())

        val deduped = deduplicateQuestionBank(pool).uniqueQuestions
        val modePool = if (allowInteractivePuzzles) {
            deduped
        } else {
            deduped.filter {
                it.type != QuestionType.WORD_MATCH && it.type != QuestionType.MINI_CROSSWORD
            }.ifEmpty { deduped }
        }

        val usedIdSet = recentlyUsedIds.toSet()
        val normById = modePool.associate { it.id to normalizeQuestionText(it.text) }
        val combinedUsedNorms = recentlyUsedNormalizedTexts.toMutableSet().apply {
            recentlyUsedIds.forEach { id ->
                normById[id]?.takeIf { it.isNotEmpty() }?.let { add(it) }
            }
        }

        val effectiveTarget = when (ageGroup) {
            AgeGroup.KIDS -> Difficulty.EASY
            AgeGroup.YOUTH -> if (targetDifficulty in setOf(Difficulty.EXPERT, Difficulty.LEGENDARY)) Difficulty.HARD else targetDifficulty
            else -> targetDifficulty
        }

        fun isUnseen(q: Question): Boolean {
            if (q.id in usedIdSet) return false
            val nt = normById[q.id] ?: normalizeQuestionText(q.text)
            return nt.isEmpty() || nt !in combinedUsedNorms
        }

        fun rankBucket(items: List<Question>): List<Question> = items.sortedWith(
            compareBy<Question> {
                if (effectiveTarget == null) 0
                else kotlin.math.abs(it.difficulty.levelWeight - effectiveTarget.levelWeight)
            }.thenBy { kotlin.random.Random.nextInt() }
        )

        val picked = mutableListOf<Question>()
        val pickedIds = mutableSetOf<String>()
        val pickedNorms = mutableSetOf<String>()
        val usedCats = mutableSetOf<QuestionCategory>()

        fun addFrom(candidates: List<Question>, diversifyCategories: Boolean) {
            val ranked = rankBucket(candidates)
            for (q in ranked) {
                if (picked.size >= count) break
                if (q.id in pickedIds) continue
                val nt = normById[q.id] ?: normalizeQuestionText(q.text)
                if (nt.isNotEmpty() && nt in pickedNorms) continue
                if (diversifyCategories && q.category in usedCats) continue
                picked.add(q)
                pickedIds.add(q.id)
                if (nt.isNotEmpty()) pickedNorms.add(nt)
                usedCats.add(q.category)
            }
        }

        // Unseen candidate tiers: strict category+age -> age alternate categories -> any unseen in bank
        val unseenAll = modePool.filter { isUnseen(it) }
        val unseenAge = if (ageGroup != null) unseenAll.filter { isQuestionSuitableForAge(it, ageGroup) } else unseenAll
        val unseenStrict = if (!allowedCategories.isNullOrEmpty()) unseenAge.filter { it.category in allowedCategories } else unseenAge

        // Tier 1: strict category + age (maximize category diversity first)
        addFrom(unseenStrict, diversifyCategories = true)
        addFrom(unseenStrict, diversifyCategories = false)

        // Tier 2: borrow unseen questions from alternative categories within age group
        if (picked.size < count) {
            addFrom(unseenAge, diversifyCategories = true)
            addFrom(unseenAge, diversifyCategories = false)
        }

        // Tier 3: borrow unseen questions from any remaining difficulty/level across the entire bank
        if (picked.size < count) {
            addFrom(unseenAll, diversifyCategories = true)
            addFrom(unseenAll, diversifyCategories = false)
        }

        // Only reset & allow repetition once the ENTIRE question bank has been exhausted!
        var exhausted = false
        var resetHistory = false
        if (picked.size < count && modePool.isNotEmpty()) {
            exhausted = true
            resetHistory = true
            val ageFallback = if (ageGroup != null) modePool.filter { isQuestionSuitableForAge(it, ageGroup) }.ifEmpty { modePool } else modePool
            val strictFallback = if (!allowedCategories.isNullOrEmpty()) ageFallback.filter { it.category in allowedCategories }.ifEmpty { ageFallback } else ageFallback
            addFrom(strictFallback, diversifyCategories = true)
            addFrom(strictFallback, diversifyCategories = false)
            if (picked.size < count) {
                addFrom(ageFallback, diversifyCategories = true)
                addFrom(modePool, diversifyCategories = false)
            }
        }

        return QuestionSelectionResult(
            questions = picked,
            bankExhausted = exhausted,
            exhaustedNoticeAr = if (exhausted) BANK_EXHAUSTED_NOTICE_AR else null,
            resetUsedHistory = resetHistory
        )
    }

    /**
     * Backwards-compatible helper delegating to [pickQuestionsWithExhaustion].
     */
    fun pickMixedQuestions(
        pool: List<Question>,
        count: Int,
        targetDifficulty: Difficulty?,
        recentlyUsedIds: List<String>,
        allowedCategories: Set<QuestionCategory>? = null,
        ageGroup: AgeGroup? = null,
        recentlyUsedNormalizedTexts: Set<String> = emptySet(),
        allowInteractivePuzzles: Boolean = true
    ): List<Question> {
        return pickQuestionsWithExhaustion(
            pool = pool,
            count = count,
            targetDifficulty = targetDifficulty,
            recentlyUsedIds = recentlyUsedIds,
            recentlyUsedNormalizedTexts = recentlyUsedNormalizedTexts,
            allowedCategories = allowedCategories,
            ageGroup = ageGroup,
            allowInteractivePuzzles = allowInteractivePuzzles
        ).questions
    }

    fun isLifelineAllowed(lifeline: LifelineType, question: Question): Boolean {
        val isInteractiveBoard = (question.type == QuestionType.WORD_MATCH && question.hasValidWordMatchPayload()) ||
            (question.type == QuestionType.MINI_CROSSWORD && question.hasValidCrosswordPayload())
        return when (lifeline) {
            LifelineType.REMOVE_TWO -> !isInteractiveBoard && question.type.supportsChoices && question.wrongAnswers.size >= 2
            LifelineType.HINT -> !question.hint.isNullOrBlank()
            LifelineType.EXTRA_TIME -> true
            LifelineType.SECOND_CHANCE -> !isInteractiveBoard && question.type.supportsChoices && question.type != QuestionType.TRUE_FALSE
            LifelineType.REVEAL_LETTER -> !isInteractiveBoard && question.type.supportsRevealLetter && question.correctAnswer.trim().length >= 2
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

