package com.alsabyani.fakkir

import com.alsabyani.fakkir.data.model.AiDifficulty
import com.alsabyani.fakkir.data.model.Difficulty
import com.alsabyani.fakkir.data.model.Question
import com.alsabyani.fakkir.data.model.QuestionCategory
import com.alsabyani.fakkir.data.model.QuestionType
import com.alsabyani.fakkir.domain.AiOpponentEngine
import com.alsabyani.fakkir.multiplayer.DuelMode
import com.alsabyani.fakkir.multiplayer.LanCodec
import com.alsabyani.fakkir.multiplayer.LanMessage
import com.alsabyani.fakkir.multiplayer.MatchConfig
import com.alsabyani.fakkir.multiplayer.PublicQuestionPayload
import com.alsabyani.fakkir.multiplayer.RoundScoreGuard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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
        guard.resetMatch()
        assertTrue(guard.acceptSubmission("m1", 0, "HOST"))
    }

    @Test
    fun lanCodecRoundTripsMessage() {
        val msg = LanMessage(
            kind = "ANSWER",
            matchId = "abc123",
            roundIndex = 2,
            questionId = "Q0046",
            senderName = "عبدالمجيد",
            senderAvatarId = "avatar_3d_scholar",
            answer = "60",
            elapsedMs = 3100L
        )
        val encoded = LanCodec.encode(msg)
        val decoded = LanCodec.decode(encoded)
        assertNotNull(decoded)
        assertEquals(msg.matchId, decoded?.matchId)
        assertEquals(msg.senderAvatarId, decoded?.senderAvatarId)
        assertEquals(msg.answer, decoded?.answer)
        assertEquals(msg.questionId, decoded?.questionId)
    }

    @Test
    fun lanCodecRoundTripsConfigQuestionAndBye() {
        val configMsg = LanMessage(
            kind = "CONFIG",
            matchId = "m42",
            senderName = "محمد",
            senderAvatarId = "avatar_3d_thinker",
            config = MatchConfig(
                duelMode = DuelMode.TURN_BASED,
                questionCount = 5,
                difficulty = Difficulty.EASY,
                secondsPerQuestion = 20
            )
        )
        val decodedConfig = LanCodec.decode(LanCodec.encode(configMsg))
        assertNotNull(decodedConfig)
        assertEquals(DuelMode.TURN_BASED, decodedConfig?.config?.duelMode)
        assertEquals(5, decodedConfig?.config?.questionCount)
        assertEquals(Difficulty.EASY, decodedConfig?.config?.difficulty)

        val questionMsg = LanMessage(
            kind = "QUESTION",
            matchId = "m42",
            roundIndex = 0,
            questionId = "Q0030",
            turnOwner = "HOST",
            question = PublicQuestionPayload(
                questionId = "Q0030",
                text = "أين تقع ساعة بيغ بن؟",
                category = QuestionCategory.GEOGRAPHY,
                type = QuestionType.IMAGE_RECOGNITION,
                difficulty = Difficulty.EASY,
                options = listOf("لندن", "باريس", "روما", "مدريد"),
                hint = "عاصمة أوروبية",
                imageKey = "img_landmark_big_ben"
            )
        )
        val decodedQ = LanCodec.decode(LanCodec.encode(questionMsg))
        assertNotNull(decodedQ)
        assertEquals("img_landmark_big_ben", decodedQ?.question?.imageKey)
        assertEquals(4, decodedQ?.question?.options?.size)
        assertEquals("HOST", decodedQ?.turnOwner)

        val byeDecoded = LanCodec.decode(LanCodec.encode(LanMessage(kind = "BYE", matchId = "m42")))
        assertEquals("BYE", byeDecoded?.kind)
    }

    @Test
    fun lanCodecFormatsAndParsesProbeAndUdpBeacon() {
        val probe = LanCodec.formatProbeReply("أحمد|البطل\n", 45454, "avatar_3d_strategist")
        val parsedProbe = LanCodec.parseProbeReply(probe)
        assertNotNull(parsedProbe)
        assertEquals(45454, parsedProbe?.first)
        assertEquals("أحمد البطل", parsedProbe?.second)
        assertEquals("avatar_3d_strategist", parsedProbe?.third)
        assertNull(LanCodec.parseProbeReply("INVALID_PACKET"))

        val beacon = LanCodec.formatUdpBeacon("سارة", 45454, "avatar_3d_scholar")
        val parsedBeacon = LanCodec.parseUdpBeacon(beacon)
        assertNotNull(parsedBeacon)
        assertEquals(45454, parsedBeacon?.first)
        assertEquals("سارة", parsedBeacon?.second)
        assertEquals("avatar_3d_scholar", parsedBeacon?.third)
        assertNull(LanCodec.parseUdpBeacon("FAKKIR_ROOM|45454|سارة|avatar_3d_scholar"))
    }
}
