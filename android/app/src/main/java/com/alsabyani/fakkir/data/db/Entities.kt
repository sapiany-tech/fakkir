package com.alsabyani.fakkir.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "questions")
data class QuestionEntity(
    @PrimaryKey val id: String,
    val text: String,
    val category: String,
    val type: String,
    val difficulty: String,
    val correctAnswer: String,
    val wrongAnswersJson: String,
    val hint: String?,
    val explanation: String?,
    val source: String?,
    val imageKey: String?,
    val reviewStatus: String
)

@Entity(tableName = "used_questions")
data class UsedQuestionEntity(
    @PrimaryKey val questionId: String,
    val lastUsedAt: Long
)

@Entity(tableName = "stage_progress")
data class StageProgressEntity(
    @PrimaryKey val stageNumber: Int,
    val completed: Boolean,
    val stars: Int,
    val bestScore: Int,
    val attempts: Int,
    val completedAt: Long
)

@Entity(tableName = "player_profile")
data class PlayerProfileEntity(
    @PrimaryKey val id: Int = 1,
    val playerName: String = "بطل فَكِّر",
    val avatarId: String = "fakkour_classic",
    val unlockedAvatarsCsv: String = "fakkour_classic",
    val activeTitle: String = "مبتدئ المعرفة",
    val xp: Int = 0,
    val level: Int = 1,
    val coins: Int = 200,
    val totalStars: Int = 0,
    val currentStage: Int = 1,
    val highestUnlockedStage: Int = 1,
    val correctAnswers: Int = 0,
    val wrongAnswers: Int = 0,
    val bestStreak: Int = 0,
    val survivalBest: Int = 0,
    val minuteBest: Int = 0,
    val aiWins: Int = 0,
    val aiLegendaryWins: Int = 0,
    val multiplayerWins: Int = 0,
    val claimedMilestonesCsv: String = ""
)

@Entity(tableName = "achievements")
data class AchievementEntity(
    @PrimaryKey val id: String,
    val unlocked: Boolean,
    val claimed: Boolean,
    val unlockedAt: Long
)

@Entity(tableName = "match_history")
data class MatchHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mode: String,
    val score: Int,
    val opponentScore: Int?,
    val won: Boolean,
    val playedAt: Long
)
