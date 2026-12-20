package com.alsabyani.fakkir.domain

import com.alsabyani.fakkir.data.model.AiDifficulty
import com.alsabyani.fakkir.data.model.Question
import kotlin.random.Random

data class AiDecision(
    val selectedAnswer: String,
    val isCorrect: Boolean,
    val thinkDelayMs: Long
)

class AiOpponentEngine(
    private val random: Random = Random.Default
) {
    /**
     * Generates an independent AI answer purely from difficulty accuracy curves.
     * It NEVER reads or peeks at the human player's choice.
     */
    fun decideAnswer(
        question: Question,
        options: List<String>,
        aiDifficulty: AiDifficulty,
        maxQuestionSeconds: Int
    ): AiDecision {
        val maxDelay = (maxQuestionSeconds * 1000L - 1200L).coerceAtLeast(aiDifficulty.minThinkMs)
        val thinkRangeEnd = minOf(aiDifficulty.maxThinkMs, maxDelay).coerceAtLeast(aiDifficulty.minThinkMs)
        val delayMs = if (thinkRangeEnd > aiDifficulty.minThinkMs) {
            random.nextLong(aiDifficulty.minThinkMs, thinkRangeEnd + 1)
        } else {
            aiDifficulty.minThinkMs
        }

        // Slightly lower AI accuracy on harder questions for realism
        val difficultyPenalty = (question.difficulty.levelWeight - 1) * 0.03
        val effectiveAccuracy = (aiDifficulty.accuracy - difficultyPenalty).coerceIn(0.32, 0.94)
        val willBeCorrect = random.nextDouble() < effectiveAccuracy

        val chosen = if (willBeCorrect) {
            question.correctAnswer
        } else {
            val wrongPool = options.filter { it != question.correctAnswer }
                .ifEmpty { question.wrongAnswers }
            if (wrongPool.isNotEmpty()) wrongPool[random.nextInt(wrongPool.size)] else "لا أعرف"
        }

        return AiDecision(
            selectedAnswer = chosen,
            isCorrect = willBeCorrect,
            thinkDelayMs = delayMs
        )
    }
}
