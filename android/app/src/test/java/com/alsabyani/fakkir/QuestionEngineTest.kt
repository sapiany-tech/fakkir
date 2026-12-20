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
}
