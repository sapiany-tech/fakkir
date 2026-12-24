package com.alsabyani.fakkir.data.model

import kotlinx.serialization.Serializable

@Serializable
enum class QuestionCategory(val labelAr: String) {
    QURAN("القرآن الكريم"),
    ISLAM("الدين الإسلامي"),
    PROPHETS("الأنبياء"),
    SEERAH("السيرة النبوية"),
    SAHABA("الصحابة"),
    GENERAL_CULTURE("الثقافة العامة"),
    HISTORY("التاريخ"),
    GEOGRAPHY("الجغرافيا"),
    SCIENCE("العلوم"),
    MATH("الرياضيات"),
    FOOTBALL("كرة القدم"),
    SPORTS("الرياضات المختلفة"),
    ANIMALS("الحيوانات"),
    NATURE("الطبيعة"),
    TECHNOLOGY("التكنولوجيا"),
    INVENTIONS("الاختراعات"),
    ARABIC_LANGUAGE("اللغة العربية"),
    RIDDLES("الألغاز والذكاء"),
    MISCELLANEOUS("معلومات متنوعة")
}

@Serializable
enum class QuestionType(val labelAr: String, val supportsChoices: Boolean, val supportsRevealLetter: Boolean) {
    MULTIPLE_CHOICE("اختيار من متعدد", true, false),
    TRUE_FALSE("صح أو خطأ", true, false),
    FILL_BLANK("أكمل العبارة", true, true),
    COMPLETE_AYAH("أكمل الآية", true, true),
    IMAGE_RECOGNITION("تعرف على الصورة", true, false),
    GUESS_CHARACTER("خمن الشخصية", true, true),
    GUESS_ANIMAL("خمن الحيوان", true, true),
    GUESS_PLACE("خمن المكان", true, true),
    RIDDLE("ألغاز ذهنية", true, true),
    FAST_MATH("حساب سريع", true, false),
    ORDER_EVENTS("ترتيب الأحداث", true, false),
    ORDER_WORDS("ترتيب الكلمات", true, false),
    SPOT_ERROR("اكتشف الخطأ", true, false),
    SPEED_QUESTION("سؤال سرعة", true, false),
    OPEN_ANSWER("إجابة دون خيارات", false, true),
    LOGIC_PUZZLE("ألغاز ذهنية ومنطقية", true, true),
    PROVERB("أمثال شعبية وعربية", true, true),
    WORD_MATCH("توصيل الكلمات", true, false),
    MINI_CROSSWORD("كلمات متقاطعة مصغّرة", true, false),
    ODD_ONE_OUT("الكلمة الدخيلة", true, false),
    SCRAMBLED_WORD("حروف مبعثرة", true, true),
    SEQUENCE_PATTERN("الأنماط والتسلسل", true, false)
}

@Serializable
enum class Difficulty(val labelAr: String, val levelWeight: Int, val basePoints: Int, val defaultSeconds: Int) {
    EASY("سهلة", 1, 100, 22),
    MEDIUM("متوسطة", 2, 150, 20),
    HARD("صعبة", 3, 220, 18),
    EXPERT("محترفة", 4, 300, 16),
    LEGENDARY("أسطورية", 5, 400, 15)
}

@Serializable
data class MatchPair(
    val left: String,
    val right: String
)

@Serializable
data class CrosswordClue(
    val number: Int,
    val direction: String, // "ACROSS" or "DOWN"
    val row: Int,
    val col: Int,
    val clue: String,
    val answer: String
)

@Serializable
data class QuestionPayload(
    val pairs: List<MatchPair> = emptyList(),
    val crosswordSize: Int = 0,
    val crosswordGrid: List<String> = emptyList(),
    val crosswordClues: List<CrosswordClue> = emptyList(),
    val proverbStart: String? = null,
    val proverbMeaning: String? = null,
    val logicSteps: List<String> = emptyList(),
    val scrambledLetters: List<String> = emptyList()
)

@Serializable
data class Question(
    val id: String,
    val text: String,
    val category: QuestionCategory,
    val type: QuestionType,
    val difficulty: Difficulty,
    val correctAnswer: String,
    val wrongAnswers: List<String> = emptyList(),
    val hint: String? = null,
    val explanation: String? = null,
    val source: String? = null,
    val imageKey: String? = null,
    val reviewStatus: String = "APPROVED",
    val ageGroup: String? = null,
    val payload: QuestionPayload? = null
) {
    val prompt: String get() = text
    val answer: String get() = correctAnswer

    fun hasValidWordMatchPayload(): Boolean {
        val pairs = payload?.pairs ?: return false
        return pairs.size >= 2 && pairs.all { it.left.isNotBlank() && it.right.isNotBlank() }
    }

    fun hasValidCrosswordPayload(): Boolean {
        val p = payload ?: return false
        return p.crosswordSize >= 2 &&
            p.crosswordGrid.size == p.crosswordSize &&
            p.crosswordClues.isNotEmpty() &&
            p.crosswordClues.all { it.clue.isNotBlank() && it.answer.isNotBlank() }
    }

    fun shuffledOptions(): List<String> {
        return when (type) {
            QuestionType.TRUE_FALSE -> listOf("صح", "خطأ")
            QuestionType.OPEN_ANSWER -> if (wrongAnswers.isNotEmpty()) (listOf(correctAnswer) + wrongAnswers).distinct().shuffled() else emptyList()
            else -> (listOf(correctAnswer) + wrongAnswers).distinct().shuffled()
        }
    }
}

enum class StageBiome(
    val labelAr: String,
    val primaryColorHex: Long,
    val secondaryColorHex: Long,
    val accentColorHex: Long
) {
    FORESTS("الغابات", 0xFF0E292B, 0xFF1A4B42, 0xFF34D399),
    MOUNTAINS("الجبال", 0xFF111C38, 0xFF283A63, 0xFF60A5FA),
    CASTLES("القلاع", 0xFF1E1740, 0xFF3A2870, 0xFFD4AF37),
    DESERT("الصحراء", 0xFF2B1C12, 0xFF5A3B1E, 0xFFF59E0B),
    ISLANDS("الجزر", 0xFF0C223B, 0xFF164E63, 0xFF38BDF8),
    FANTASY_CITIES("المدن الخيالية", 0xFF22133C, 0xFF4C1D95, 0xFFE879F9),
    SPACE_WORLDS("العوالم الفضائية", 0xFF090B1A, 0xFF1E1B4B, 0xFF818CF8),
    LUMINOUS_PASSAGES("الممرات المضيئة", 0xFF141838, 0xFF1D4ED8, 0xFFFDE047)
}

data class Stage(
    val number: Int,
    val difficulty: Difficulty,
    val biome: StageBiome,
    val questionCount: Int = 1,
    val isMilestone: Boolean = number % 50 == 0,
    val isMajorMilestone: Boolean = number % 100 == 0,
    val rewardCoins: Int = when {
        number % 100 == 0 -> 500
        number % 50 == 0 -> 250
        else -> 40 + (number / 25) * 5
    },
    val completed: Boolean = false,
    val stars: Int = 0,
    val bestScore: Int = 0,
    val attempts: Int = 0,
    val unlocked: Boolean = number == 1
)

enum class LifelineType(val labelAr: String, val costCoins: Int) {
    REMOVE_TWO("حذف إجابتين", 30),
    HINT("تلميح", 20),
    EXTRA_TIME("وقت إضافي", 25),
    SECOND_CHANCE("فرصة ثانية", 45),
    REVEAL_LETTER("كشف حرف", 35)
}

enum class AiDifficulty(
    val labelAr: String,
    val botNameAr: String,
    val accuracy: Double,
    val minThinkMs: Long,
    val maxThinkMs: Long
) {
    BEGINNER("مبتدئ", "فكّور المتدرّب", 0.50, 4800L, 10500L),
    INTERMEDIATE("متوسط", "فكّور الباحث", 0.68, 3400L, 8200L),
    PRO("محترف", "فكّور الحكيم", 0.82, 2400L, 6200L),
    LEGENDARY("أسطوري", "فكّور الأسطورة", 0.91, 1700L, 4600L)
}

enum class GameMode(val labelAr: String) {
    STAGE_JOURNEY("رحلة المراحل"),
    VS_AI("ضد الكمبيوتر"),
    SURVIVAL("تحدي البقاء"),
    MINUTE_CHALLENGE("تحدي الدقيقة"),
    HOTSPOT_MULTIPLAYER("تحدي الأصدقاء")
}

enum class AgeGroup(
    val labelAr: String,
    val rangeAr: String,
    val descriptionAr: String,
    val minAge: Int,
    val maxAge: Int
) {
    KIDS("أطفال", "6 – 12 سنة", "أسئلة ممتعة ومبسّطة تناسب الأبطال الصغار", 6, 12),
    YOUTH("شباب", "13 – 17 سنة", "تحديات متوازنة وتدريجية لتنمية الذكاء", 13, 17),
    ADULTS("كبار", "18+ سنة", "رحلة معرفية متكاملة تشمل جميع المستويات", 18, 99);

    companion object {
        fun fromAge(age: Int): AgeGroup = when {
            age in 1..12 -> KIDS
            age in 13..17 -> YOUTH
            else -> ADULTS
        }
    }
}

data class PlayerAvatarCharacter(
    val id: String,
    val titleAr: String,
    val subtitleAr: String
)

val CHARACTER_AVATARS_3D = listOf(
    PlayerAvatarCharacter("avatar_3d_explorer", "المستكشف", "شخصية ثلاثية الأبعاد بروح المغامرة"),
    PlayerAvatarCharacter("avatar_3d_scholar", "الباحثة", "شخصية ثلاثية الأبعاد بروح المعرفة"),
    PlayerAvatarCharacter("avatar_3d_thinker", "المفكر الصغير", "شخصية ثلاثية الأبعاد مثالية للأطفال"),
    PlayerAvatarCharacter("avatar_3d_strategist", "الحكيم", "شخصية ثلاثية الأبعاد بهدوء وثقة")
)

data class AvatarOption(
    val id: String,
    val titleAr: String,
    val unlockCost: Int
)

val DEFAULT_AVATARS = listOf(
    AvatarOption("fakkour_classic", "فكّور الكلاسيكي", 0),
    AvatarOption("scholar_gold", "الحكيم الذهبي", 250),
    AvatarOption("desert_knight", "فارس الصحراء", 400),
    AvatarOption("cosmic_mind", "رائد الفكر", 650),
    AvatarOption("royal_sage", "المفكر الملكي", 950)
)

data class AchievementItem(
    val id: String,
    val titleAr: String,
    val descriptionAr: String,
    val target: Int,
    val current: Int,
    val rewardCoins: Int,
    val unlocked: Boolean,
    val claimed: Boolean
)

object PraiseMessages {
    private val stagePassedTemplates = listOf(
        "أداء مُبهر يا {name}! انتقلت إلى المرحلة {next} بجدارة.",
        "عبقريّ يا {name}! خطوة ذهبية جديدة نحو القمة.",
        "إبداعٌ لا يُضاهى يا {name}! عقلك يتفوّق في كل تحدٍّ.",
        "مذهل يا {name}! تجاوزت المرحلة {stage} بثقة وتميّز.",
        "تهانينا يا {name}! تفتح الآن أبواب المرحلة {next}.",
        "رائع يا {name}! ذكاؤك وتركيزك يصنعان الفارق دائماً.",
        "إنجازٌ استثنائي يا {name}! واصل هذا التألق الرائع."
    )

    private val perfectTemplates = listOf(
        "علامة كاملة يا {name}! أنت أسطورة هذه المرحلة.",
        "ثلاث نجوم ذهبية يا {name}! أداء يفوق التوقعات.",
        "بلا أي خطأ يا {name}! فخرٌ وإبداعٌ حقيقي."
    )

    private val retryTemplates = listOf(
        "محاولة طيّبة يا {name}! ركّز قليلاً وستتألق في المرة القادمة.",
        "لا بأس يا {name}! كل خطوة تقرّبك من الإتقان."
    )

    fun forStageResult(playerName: String, stageNumber: Int, earnedStars: Int): String {
        val safeName = playerName.trim().ifEmpty { "بطل فَكِّر" }
        val nextStage = stageNumber + 1
        val pool = when {
            earnedStars >= 3 -> perfectTemplates
            earnedStars >= 1 -> stagePassedTemplates
            else -> retryTemplates
        }
        val index = (stageNumber + earnedStars + safeName.hashCode().let { if (it < 0) -it else it }) % pool.size
        return pool[index]
            .replace("{name}", safeName)
            .replace("{stage}", "$stageNumber")
            .replace("{next}", "$nextStage")
    }
}

