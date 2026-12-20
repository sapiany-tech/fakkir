package com.alsabyani.fakkir.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        QuestionEntity::class,
        UsedQuestionEntity::class,
        StageProgressEntity::class,
        PlayerProfileEntity::class,
        AchievementEntity::class,
        MatchHistoryEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class FakkirDatabase : RoomDatabase() {
    abstract fun questionDao(): QuestionDao
    abstract fun stageProgressDao(): StageProgressDao
    abstract fun profileDao(): ProfileDao
    abstract fun achievementDao(): AchievementDao
    abstract fun matchHistoryDao(): MatchHistoryDao

    companion object {
        @Volatile
        private var INSTANCE: FakkirDatabase? = null

        fun getInstance(context: Context): FakkirDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    FakkirDatabase::class.java,
                    "fakkir_local.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
