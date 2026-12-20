package com.alsabyani.fakkir

import com.alsabyani.fakkir.data.model.AiDifficulty
import com.alsabyani.fakkir.data.model.Difficulty
import com.alsabyani.fakkir.data.model.Question
import com.alsabyani.fakkir.data.model.QuestionCategory
import com.alsabyani.fakkir.data.model.QuestionType
import com.alsabyani.fakkir.domain.AiOpponentEngine
import com.alsabyani.fakkir.multiplayer.LanCodec
import com.alsabyani.fakkir.multiplayer.LanMessage
import com.alsabyani.fakkir.multiplayer.RoundScoreGuard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class AiAndMultiplayerTest {
    @Test
    fun aiOpponentProducesRealisticMistakesAcrossTrials() {
        val q = Question("Q1", "سؤال تجريبي", QuestionCategory.SCIENCE, QuestionType.MULTIPLE_CHOICE, Difficulty.EASY, "أ", listOf("ب", "ج", "د"))
        val engine = AiOpponentEngine(Random(42))
        var correctCount = 0
        repeat(100) {
            val res = engine.decideAnswer(q, listOf("أ", "ب", "ج", "د"), AiDifficulty.BEGINNER, 20)
            if (res.isCorrect) correctCount++
            assertTrue(res.thinkDelayMs in AiDifficulty.BEGINNER.minThinkMs..20_000L)
        }
        // Beginner should NOT get 100% or 0%
        assertTrue(correctCount in 25..78)
    }

    @Test
    fun roundScoreGuardPreventsDoubleScoring() {
        val guard = RoundScoreGuard()
        assertTrue(guard.acceptSubmission("m1", 0, "HOST"))
        assertFalse(guard.acceptSubmission("m1", 0, "HOST"))
        assertTrue(guard.acceptSubmission("m1", 0, "GUEST"))
        assertTrue(guard.acceptSubmission("m1", 1, "HOST"))
    }

    @Test
    fun lanCodecRoundTripsMessage() {
        val msg = LanMessage(
            kind = "ANSWER",
            matchId = "abc123",
            roundIndex = 2,
            questionId = "Q0046",
            senderName = "عبدالمجيد",
            answer = "60",
            elapsedMs = 3100L
        )
        val encoded = LanCodec.encode(msg)
        val decoded = LanCodec.decode(encoded)
        assertNotNull(decoded)
        assertEquals(msg.matchId, decoded?.matchId)
        assertEquals(msg.answer, decoded?.answer)
        assertEquals(msg.questionId, decoded?.questionId)
    }
}
