package com.alsabyani.fakkir

import com.alsabyani.fakkir.data.model.Difficulty
import com.alsabyani.fakkir.data.model.LifelineType
import com.alsabyani.fakkir.data.model.Question
import com.alsabyani.fakkir.data.model.QuestionCategory
import com.alsabyani.fakkir.data.model.QuestionType
import com.alsabyani.fakkir.domain.JsonQuestionValidator
import com.alsabyani.fakkir.domain.QuestionEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QuestionEngineTest {
    private val sample = listOf(
        Question("1", "سؤال قرآن؟", QuestionCategory.QURAN, QuestionType.COMPLETE_AYAH, Difficulty.EASY, "خَلَقَ", listOf("علم", "كتب", "هدى"), hint = "سورة العلق"),
        Question("2", "سؤال رياضيات؟", QuestionCategory.MATH, QuestionType.FAST_MATH, Difficulty.EASY, "60", listOf("50", "55", "70")),
        Question("3", "سؤال علوم؟", QuestionCategory.SCIENCE, QuestionType.TRUE_FALSE, Difficulty.EASY, "صح", listOf("خطأ")),
        Question("4", "سؤال لغز؟", QuestionCategory.RIDDLES, QuestionType.RIDDLE, Difficulty.MEDIUM, "الحفرة", listOf("القلم", "الكتاب", "الثلج"), hint = "في الأرض"),
        Question("5", "سؤال لغة؟", QuestionCategory.ARABIC_LANGUAGE, QuestionType.OPEN_ANSWER, Difficulty.EASY, "علوم", listOf("علماء"))
    )

    @Test
    fun arabicNormalizationIgnoresTashkeelAndHamza() {
        assertEquals(
            QuestionEngine.normalizeArabicAnswer("خَلَقَ"),
            QuestionEngine.normalizeArabicAnswer("خلق")
        )
        assertEquals(
            QuestionEngine.normalizeArabicAnswer("إسلامية"),
            QuestionEngine.normalizeArabicAnswer("اسلاميه")
        )
    }

    @Test
    fun mixesCategoriesAndAvoidsRecentlyUsed() {
        val picked = QuestionEngine.pickMixedQuestions(sample, 4, Difficulty.EASY, recentlyUsedIds = listOf("1", "2"))
        assertEquals(4, picked.size)
        assertEquals(4, picked.map { it.category }.toSet().size)
    }

    @Test
    fun enforcesLifelineCompatibility() {
        val tf = sample[2]
        val open = sample[4]
        val riddle = sample[3]
        assertFalse(QuestionEngine.isLifelineAllowed(LifelineType.REMOVE_TWO, tf))
        assertFalse(QuestionEngine.isLifelineAllowed(LifelineType.SECOND_CHANCE, tf))
        assertFalse(QuestionEngine.isLifelineAllowed(LifelineType.REMOVE_TWO, open))
        assertTrue(QuestionEngine.isLifelineAllowed(LifelineType.REVEAL_LETTER, open))
        assertTrue(QuestionEngine.isLifelineAllowed(LifelineType.HINT, riddle))
    }

    @Test
    fun validatorRejectsDuplicatesAndInvalidPacks() {
        val raw = """
            [
              {"id":"X1","text":"ما عاصمة اليمن؟","category":"GEOGRAPHY","type":"MULTIPLE_CHOICE","difficulty":"EASY","correctAnswer":"صنعاء","wrongAnswers":["عدن","تعز","إب"],"reviewStatus":"APPROVED"},
              {"id":"X1","text":"ما عاصمة اليمن مكرر؟","category":"GEOGRAPHY","type":"MULTIPLE_CHOICE","difficulty":"EASY","correctAnswer":"صنعاء","wrongAnswers":["عدن"],"reviewStatus":"APPROVED"}
            ]
        """.trimIndent()
        val report = JsonQuestionValidator.validatePack(raw, emptySet(), emptySet())
        assertEquals(1, report.accepted.size)
        assertEquals(1, report.duplicateCount)
    }

    @Test
    fun matchesArabicAnswerWithOrWithoutDefiniteArticle() {
        val yenQuestion = Question(
            "Y1",
            "ما العملة الرسمية لليابان؟",
            QuestionCategory.GEOGRAPHY,
            QuestionType.MULTIPLE_CHOICE,
            Difficulty.EASY,
            "الين",
            listOf("الوون", "اليوان", "البيزو")
        )
        assertTrue(QuestionEngine.isAnswerCorrect(yenQuestion, "الين"))
        assertTrue(QuestionEngine.isAnswerCorrect(yenQuestion, "ين"))
        assertFalse(QuestionEngine.isAnswerCorrect(yenQuestion, "الوون"))
    }

    @Test
    fun kidsAgeGroupFiltersOutHardAndExpertQuestions() {
        val mixedPool = listOf(
            sample[0],
            Question("H1", "سؤال صعب؟", QuestionCategory.HISTORY, QuestionType.MULTIPLE_CHOICE, Difficulty.HARD, "ج", listOf("أ", "ب", "د")),
            Question("E1", "سؤال محترف؟", QuestionCategory.SCIENCE, QuestionType.MULTIPLE_CHOICE, Difficulty.EXPERT, "ج", listOf("أ", "ب", "د"))
        )
        val picked = QuestionEngine.pickMixedQuestions(
            pool = mixedPool,
            count = 1,
            targetDifficulty = Difficulty.EXPERT,
            recentlyUsedIds = emptyList(),
            ageGroup = com.alsabyani.fakkir.data.model.AgeGroup.KIDS
        )
        assertEquals(1, picked.size)
        assertEquals(Difficulty.EASY, picked.first().difficulty)
    }

    @Test
    fun praiseMessageIncludesPlayerName() {
        val msg = com.alsabyani.fakkir.data.model.PraiseMessages.forStageResult("محمد", 1, 3)
        assertTrue(msg.contains("محمد"))
    }

    @Test
    fun normalizeQuestionTextRemovesPunctuationAndTashkeel() {
        assertEquals(
            QuestionEngine.normalizeQuestionText("مَا عَاصِمَةُ اليَمَنِ؟!"),
            QuestionEngine.normalizeQuestionText("ما عاصمة   اليمن")
        )
    }

    @Test
    fun deduplicateQuestionBankRemovesDuplicatesByIdAndNormalizedText() {
        val dupPool = listOf(
            Question("A1", "مَا هُوَ أَكْبَرُ كَوْكَبٍ؟", QuestionCategory.SCIENCE, QuestionType.MULTIPLE_CHOICE, Difficulty.EASY, "المشتري", listOf("المريخ")),
            Question("A2", "ما هو اكبر كوكب", QuestionCategory.SCIENCE, QuestionType.MULTIPLE_CHOICE, Difficulty.EASY, "المشتري", listOf("زحل")),
            Question("A1", "سؤال مختلف بنفس المعرف؟", QuestionCategory.SCIENCE, QuestionType.MULTIPLE_CHOICE, Difficulty.EASY, "أ", listOf("ب")),
            Question("A3", "ما عاصمة الأردن؟", QuestionCategory.GEOGRAPHY, QuestionType.MULTIPLE_CHOICE, Difficulty.EASY, "عمّان", listOf("إربد"))
        )
        val result = QuestionEngine.deduplicateQuestionBank(dupPool)
        assertEquals(2, result.uniqueQuestions.size)
        assertEquals(2, result.duplicateCount)
    }

    @Test
    fun selectorAvoidsRepetitionAcrossRoundsAndWarnsOnlyWhenBankExhausted() {
        val bank = (1..6).map { i ->
            Question("U$i", "سؤال فريد رقم $i؟", QuestionCategory.GENERAL_CULTURE, QuestionType.MULTIPLE_CHOICE, Difficulty.EASY, "ج$i", listOf("خ1", "خ2"))
        }
        val round1 = QuestionEngine.pickQuestionsWithExhaustion(
            pool = bank,
            count = 3,
            targetDifficulty = Difficulty.EASY,
            recentlyUsedIds = emptyList()
        )
        assertFalse(round1.bankExhausted)
        assertEquals(3, round1.questions.size)

        val usedIds = round1.questions.map { it.id }
        val usedNorms = round1.questions.map { QuestionEngine.normalizeQuestionText(it.text) }.toSet()

        val round2 = QuestionEngine.pickQuestionsWithExhaustion(
            pool = bank,
            count = 3,
            targetDifficulty = Difficulty.EASY,
            recentlyUsedIds = usedIds,
            recentlyUsedNormalizedTexts = usedNorms
        )
        assertFalse(round2.bankExhausted)
        assertTrue(round2.questions.none { it.id in usedIds })

        // Now all 6 are exhausted — round 3 triggers reset & clear Arabic notice
        val allUsedIds = usedIds + round2.questions.map { it.id }
        val allUsedNorms = usedNorms + round2.questions.map { QuestionEngine.normalizeQuestionText(it.text) }
        val round3 = QuestionEngine.pickQuestionsWithExhaustion(
            pool = bank,
            count = 3,
            targetDifficulty = Difficulty.EASY,
            recentlyUsedIds = allUsedIds,
            recentlyUsedNormalizedTexts = allUsedNorms
        )
        assertTrue(round3.bankExhausted)
        assertTrue(round3.resetUsedHistory)
        assertTrue(!round3.exhaustedNoticeAr.isNullOrBlank())
    }

    @Test
    fun interactivePuzzlePayloadValidatorsTriggerSafeFallbackWhenIncomplete() {
        val brokenMatch = Question(
            "WM_BROKEN",
            "توصيل ناقص",
            QuestionCategory.GENERAL_CULTURE,
            QuestionType.WORD_MATCH,
            Difficulty.EASY,
            "صحيح",
            listOf("خطأ")
        )
        assertFalse(brokenMatch.hasValidWordMatchPayload())

        val validMatch = brokenMatch.copy(
            payload = com.alsabyani.fakkir.data.model.QuestionPayload(
                pairs = listOf(
                    com.alsabyani.fakkir.data.model.MatchPair("اليمن", "صنعاء"),
                    com.alsabyani.fakkir.data.model.MatchPair("مصر", "القاهرة")
                )
            )
        )
        assertTrue(validMatch.hasValidWordMatchPayload())

        val brokenCrossword = Question(
            "CW_BROKEN",
            "تقاطع ناقص",
            QuestionCategory.GENERAL_CULTURE,
            QuestionType.MINI_CROSSWORD,
            Difficulty.EASY,
            "قمر / قلم",
            listOf("شمس / كتب")
        )
        assertFalse(brokenCrossword.hasValidCrosswordPayload())
    }

    @Test
    fun crashInspiredTypesDeserializeAndValidateCleanly() {
        val raw = """
            [
              {"id":"CR1","text":"استخرج الكلمة الدخيلة في المجموعة: النيل — الأحمر — دجلة — الفرات؟","category":"GEOGRAPHY","type":"ODD_ONE_OUT","difficulty":"MEDIUM","correctAnswer":"الأحمر","wrongAnswers":["النيل","دجلة","الفرات"],"reviewStatus":"APPROVED"},
              {"id":"SW1","text":"كوّن الكلمة الصحيحة من الحروف المبعثرة: جسيم أولي يحمل طاقة الضوء","category":"SCIENCE","type":"SCRAMBLED_WORD","difficulty":"MEDIUM","correctAnswer":"فوتون","wrongAnswers":["نيوترون","بروتون","إلكترون"],"payload":{"scrambledLetters":["ت","ف","ن","و","و"]},"reviewStatus":"APPROVED"},
              {"id":"SQ1","text":"ما العدد التالي في المتسلسلة: 3 ، 7 ، 12 ، 18 ، 25 ، ؟","category":"MATH","type":"SEQUENCE_PATTERN","difficulty":"MEDIUM","correctAnswer":"33","wrongAnswers":["30","36","40"],"reviewStatus":"APPROVED"}
            ]
        """.trimIndent()
        val report = JsonQuestionValidator.validatePack(raw, emptySet(), emptySet())
        assertEquals(3, report.accepted.size)
        assertEquals(0, report.rejectedCount)
        assertEquals(5, report.accepted[1].payload?.scrambledLetters?.size)
        assertTrue(report.accepted.none { q ->
            (listOf(q.correctAnswer) + q.wrongAnswers).any { it.contains("(") && it.contains(")") }
        })
    }
}

