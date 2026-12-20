package com.alsabyani.fakkir.multiplayer

import com.alsabyani.fakkir.data.model.Difficulty
import com.alsabyani.fakkir.data.model.QuestionCategory
import com.alsabyani.fakkir.data.model.QuestionType
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
enum class DuelMode(val labelAr: String, val descriptionAr: String) {
    DIRECT("المواجهة المباشرة", "يظهر السؤال للطرفين معاً، وأول إجابة صحيحة تكسب النقاط."),
    TURN_BASED("المواجهة بالتناوب", "لكل لاعب دوره ووقته المستقل بنفس عدد الأسئلة المتكافئة.")
}

@Serializable
data class MatchConfig(
    val duelMode: DuelMode = DuelMode.DIRECT,
    val questionCount: Int = 7,
    val difficulty: Difficulty = Difficulty.MEDIUM,
    val secondsPerQuestion: Int = 20,
    val categories: List<QuestionCategory> = emptyList()
)

@Serializable
data class PublicQuestionPayload(
    val questionId: String,
    val text: String,
    val category: QuestionCategory,
    val type: QuestionType,
    val difficulty: Difficulty,
    val options: List<String>,
    val hint: String? = null,
    val imageKey: String? = null
)

@Serializable
data class LanMessage(
    val kind: String, // HELLO, WELCOME, CONFIG, QUESTION, ANSWER, ROUND_RESULT, MATCH_END, PING, PONG, RECONNECT, ERROR
    val matchId: String = "",
    val roundIndex: Int = -1,
    val questionId: String = "",
    val senderName: String = "",
    val answer: String = "",
    val elapsedMs: Long = 0L,
    val hostScore: Int = 0,
    val guestScore: Int = 0,
    val turnOwner: String = "BOTH", // HOST, GUEST, BOTH
    val correctAnswerReveal: String = "",
    val explanationReveal: String = "",
    val winnerName: String = "",
    val config: MatchConfig? = null,
    val question: PublicQuestionPayload? = null,
    val errorText: String = ""
)

object LanCodec {
    const val DEFAULT_TCP_PORT = 45454
    const val DEFAULT_UDP_PORT = 45455
    const val NSD_SERVICE_TYPE = "_fakkir._tcp."
    const val MAX_LINE_BYTES = 16_384

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = false
    }

    fun encode(msg: LanMessage): String = json.encodeToString(msg)

    fun decode(rawLine: String): LanMessage? {
        if (rawLine.length > MAX_LINE_BYTES || rawLine.isBlank()) return null
        return try {
            json.decodeFromString<LanMessage>(rawLine)
        } catch (_: Exception) {
            null
        }
    }
}

/**
 * Host-authoritative scoring guard: deduplicates (roundIndex, playerId) submissions
 * so double-taps or replayed packets can never award points twice.
 */
class RoundScoreGuard {
    private val submittedKeys = mutableSetOf<String>()

    fun resetMatch() {
        submittedKeys.clear()
    }

    fun acceptSubmission(matchId: String, roundIndex: Int, playerId: String): Boolean {
        val key = "$matchId|$roundIndex|$playerId"
        return submittedKeys.add(key)
    }
}
