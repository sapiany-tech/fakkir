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
    val difficulty: Difficulty = Difficulty.EASY,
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
    val kind: String, // HELLO, WELCOME, CONFIG, QUESTION, ANSWER, ROUND_RESULT, MATCH_END, PING, PONG, RECONNECT, BYE, ERROR
    val matchId: String = "",
    val roundIndex: Int = -1,
    val questionId: String = "",
    val senderName: String = "",
    val senderAvatarId: String = "avatar_3d_explorer",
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
    const val PROBE_REQUEST = "FAKKIR_PROBE"
    const val PROBE_REPLY_PREFIX = "FAKKIR_ROOM|"
    const val UDP_DISCOVER = "FAKKIR_DISCOVER"
    const val UDP_HOST_PREFIX = "FAKKIR_HOST|"
    const val MAX_LINE_BYTES = 32_768

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        coerceInputValues = true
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

    fun formatProbeReply(hostName: String, port: Int, avatarId: String): String {
        val safeName = hostName.replace("|", " ").replace("\n", " ").trim().ifEmpty { "غرفة فَكِّر" }
        val safeAvatar = avatarId.replace("|", "").replace("\n", "").trim().ifEmpty { "avatar_3d_explorer" }
        return "$PROBE_REPLY_PREFIX$port|$safeName|$safeAvatar"
    }

    fun parseProbeReply(raw: String): Triple<Int, String, String>? {
        if (!raw.startsWith(PROBE_REPLY_PREFIX)) return null
        val parts = raw.split("|")
        val port = parts.getOrNull(1)?.toIntOrNull() ?: DEFAULT_TCP_PORT
        val name = parts.getOrNull(2)?.trim().orEmpty().ifEmpty { "غرفة فَكِّر" }
        val avatarId = parts.getOrNull(3)?.trim().orEmpty().ifEmpty { "avatar_3d_explorer" }
        return Triple(port, name, avatarId)
    }

    fun formatUdpBeacon(hostName: String, port: Int, avatarId: String): String {
        val safeName = hostName.replace("|", " ").replace("\n", " ").trim().ifEmpty { "غرفة فَكِّر" }
        val safeAvatar = avatarId.replace("|", "").replace("\n", "").trim().ifEmpty { "avatar_3d_explorer" }
        return "$UDP_HOST_PREFIX$port|$safeName|$safeAvatar"
    }

    fun parseUdpBeacon(raw: String): Triple<Int, String, String>? {
        if (!raw.startsWith(UDP_HOST_PREFIX)) return null
        val parts = raw.split("|")
        val port = parts.getOrNull(1)?.toIntOrNull() ?: DEFAULT_TCP_PORT
        val name = parts.getOrNull(2)?.trim().orEmpty().ifEmpty { "غرفة فَكِّر" }
        val avatarId = parts.getOrNull(3)?.trim().orEmpty().ifEmpty { "avatar_3d_explorer" }
        return Triple(port, name, avatarId)
    }
}

/**
 * Host-authoritative scoring guard: deduplicates (roundIndex, playerId) submissions
 * so double-taps or replayed packets can never award points twice.
 */
class RoundScoreGuard {
    private val submittedKeys = mutableSetOf<String>()

    @Synchronized
    fun resetMatch() {
        submittedKeys.clear()
    }

    @Synchronized
    fun acceptSubmission(matchId: String, roundIndex: Int, playerId: String): Boolean {
        val key = "$matchId|$roundIndex|$playerId"
        return submittedKeys.add(key)
    }
}
