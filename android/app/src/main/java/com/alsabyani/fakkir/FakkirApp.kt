package com.alsabyani.fakkir

import android.app.Application
import com.alsabyani.fakkir.data.db.FakkirDatabase
import com.alsabyani.fakkir.data.prefs.SettingsDataStore
import com.alsabyani.fakkir.data.repository.GameRepository
import com.alsabyani.fakkir.data.repository.QuestionRepository
import com.alsabyani.fakkir.domain.GameAudioManager

class FakkirApp : Application() {
    lateinit var database: FakkirDatabase
        private set
    lateinit var settingsDataStore: SettingsDataStore
        private set
    lateinit var questionRepository: QuestionRepository
        private set
    lateinit var gameRepository: GameRepository
        private set
    lateinit var audioManager: GameAudioManager
        private set

    override fun onCreate() {
        super.onCreate()
        database = FakkirDatabase.getInstance(this)
        settingsDataStore = SettingsDataStore(this)
        questionRepository = QuestionRepository(this, database, settingsDataStore)
        gameRepository = GameRepository(database)
        audioManager = GameAudioManager(this)
    }

    override fun onTerminate() {
        audioManager.release()
        super.onTerminate()
    }
}
