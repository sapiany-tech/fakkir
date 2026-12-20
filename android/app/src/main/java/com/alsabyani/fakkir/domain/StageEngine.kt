package com.alsabyani.fakkir.domain

import com.alsabyani.fakkir.data.db.StageProgressEntity
import com.alsabyani.fakkir.data.model.Difficulty
import com.alsabyani.fakkir.data.model.Stage
import com.alsabyani.fakkir.data.model.StageBiome

object StageEngine {
    const val DEFAULT_TOTAL_STAGES = 1000
    const val MAX_EXPANDABLE_STAGES = 5000
    const val DEFAULT_QUESTIONS_PER_STAGE = 5

    fun difficultyForStage(stageNumber: Int): Difficulty {
        val s = stageNumber.coerceAtLeast(1)
        return when {
            s <= 100 -> Difficulty.EASY
            s <= 300 -> Difficulty.MEDIUM
            s <= 600 -> Difficulty.HARD
            s <= 850 -> Difficulty.EXPERT
            else -> Difficulty.LEGENDARY
        }
    }

    fun biomeForStage(stageNumber: Int): StageBiome {
        val biomes = StageBiome.entries
        val index = ((stageNumber.coerceAtLeast(1) - 1) / 125) % biomes.size
        return biomes[index]
    }

    fun buildStage(
        stageNumber: Int,
        progress: StageProgressEntity?,
        highestUnlockedStage: Int,
        questionsPerStage: Int = DEFAULT_QUESTIONS_PER_STAGE
    ): Stage {
        val clamped = stageNumber.coerceAtLeast(1)
        return Stage(
            number = clamped,
            difficulty = difficultyForStage(clamped),
            biome = biomeForStage(clamped),
            questionCount = questionsPerStage,
            completed = progress?.completed == true,
            stars = progress?.stars ?: 0,
            bestScore = progress?.bestScore ?: 0,
            attempts = progress?.attempts ?: 0,
            unlocked = clamped <= highestUnlockedStage
        )
    }

    fun buildStageList(
        totalStages: Int = DEFAULT_TOTAL_STAGES,
        progressMap: Map<Int, StageProgressEntity>,
        highestUnlockedStage: Int
    ): List<Stage> {
        val count = totalStages.coerceIn(1, MAX_EXPANDABLE_STAGES)
        return (1..count).map { num ->
            buildStage(num, progressMap[num], highestUnlockedStage)
        }
    }

    fun starsForAccuracy(correct: Int, total: Int): Int {
        if (total <= 0) return 0
        val ratio = correct.toDouble() / total.toDouble()
        return when {
            ratio >= 0.99 -> 3
            ratio >= 0.70 -> 2
            ratio >= 0.40 -> 1
            else -> 0
        }
    }

    fun isMilestoneStage(stageNumber: Int): Boolean = stageNumber > 0 && stageNumber % 50 == 0
    fun isMajorMilestoneStage(stageNumber: Int): Boolean = stageNumber > 0 && stageNumber % 100 == 0
}
