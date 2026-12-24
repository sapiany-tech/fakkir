package com.alsabyani.fakkir

import com.alsabyani.fakkir.data.model.Difficulty
import com.alsabyani.fakkir.domain.StageEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StageEngineTest {
    @Test
    fun difficultyRangesMatchDesignSpec() {
        assertEquals(Difficulty.EASY, StageEngine.difficultyForStage(1))
        assertEquals(Difficulty.EASY, StageEngine.difficultyForStage(60))
        assertEquals(Difficulty.MEDIUM, StageEngine.difficultyForStage(61))
        assertEquals(Difficulty.MEDIUM, StageEngine.difficultyForStage(260))
        assertEquals(Difficulty.HARD, StageEngine.difficultyForStage(261))
        assertEquals(Difficulty.HARD, StageEngine.difficultyForStage(580))
        assertEquals(Difficulty.EXPERT, StageEngine.difficultyForStage(581))
        assertEquals(Difficulty.EXPERT, StageEngine.difficultyForStage(850))
        assertEquals(Difficulty.LEGENDARY, StageEngine.difficultyForStage(851))
        assertEquals(Difficulty.LEGENDARY, StageEngine.difficultyForStage(1000))
    }

    @Test
    fun builds1000AndExpandableStages() {
        val list1000 = StageEngine.buildStageList(1000, emptyMap(), highestUnlockedStage = 1)
        assertEquals(1000, list1000.size)
        assertTrue(list1000.first().unlocked)
        assertFalse(list1000[1].unlocked)

        val list2500 = StageEngine.buildStageList(2500, emptyMap(), highestUnlockedStage = 5)
        assertEquals(2500, list2500.size)
        assertTrue(list2500[4].unlocked)
        assertFalse(list2500[5].unlocked)
    }

    @Test
    fun milestonesEvery50And100() {
        assertTrue(StageEngine.isMilestoneStage(50))
        assertTrue(StageEngine.isMilestoneStage(100))
        assertFalse(StageEngine.isMilestoneStage(49))
        assertTrue(StageEngine.isMajorMilestoneStage(100))
        assertFalse(StageEngine.isMajorMilestoneStage(50))
    }

    @Test
    fun starCalculationAccurate() {
        assertEquals(1, StageEngine.DEFAULT_QUESTIONS_PER_STAGE)
        assertEquals(3, StageEngine.starsForAccuracy(1, 1))
        assertEquals(0, StageEngine.starsForAccuracy(0, 1))
        assertEquals(3, StageEngine.starsForAccuracy(5, 5))
        assertEquals(2, StageEngine.starsForAccuracy(4, 5))
        assertEquals(1, StageEngine.starsForAccuracy(2, 5))
        assertEquals(0, StageEngine.starsForAccuracy(1, 5))
    }
}
