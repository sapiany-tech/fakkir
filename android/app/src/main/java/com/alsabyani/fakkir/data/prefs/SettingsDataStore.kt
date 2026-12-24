package com.alsabyani.fakkir.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.alsabyani.fakkir.data.model.AgeGroup
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "fakkir_settings")

data class GameSettings(
    val musicEnabled: Boolean = true,
    val sfxEnabled: Boolean = true,
    val volume: Float = 0.75f,
    val questionSeconds: Int = 20,
    val vibrationEnabled: Boolean = true,
    val reduceEffects: Boolean = false,
    val reduceMotion: Boolean = false,
    val onboardingCompleted: Boolean = false,
    val playerAge: Int = 18,
    val characterAvatarId: String = "avatar_3d_explorer",
    val showPraiseBanner: Boolean = true
) {
    val ageGroup: AgeGroup get() = AgeGroup.fromAge(playerAge)
}

class SettingsDataStore(private val context: Context) {
    private object Keys {
        val MUSIC = booleanPreferencesKey("music_enabled")
        val SFX = booleanPreferencesKey("sfx_enabled")
        val VOLUME = floatPreferencesKey("volume")
        val QUESTION_SECONDS = intPreferencesKey("question_seconds")
        val VIBRATION = booleanPreferencesKey("vibration_enabled")
        val REDUCE_EFFECTS = booleanPreferencesKey("reduce_effects")
        val REDUCE_MOTION = booleanPreferencesKey("reduce_motion")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val PLAYER_AGE = intPreferencesKey("player_age")
        val CHARACTER_AVATAR_ID = stringPreferencesKey("character_avatar_id")
        val SHOW_PRAISE_BANNER = booleanPreferencesKey("show_praise_banner")
        val USED_NORMALIZED_TEXTS = stringSetPreferencesKey("used_question_norm_texts")
    }

    val settingsFlow: Flow<GameSettings> = context.settingsDataStore.data.map { prefs ->
        GameSettings(
            musicEnabled = prefs[Keys.MUSIC] ?: true,
            sfxEnabled = prefs[Keys.SFX] ?: true,
            volume = prefs[Keys.VOLUME] ?: 0.75f,
            questionSeconds = (prefs[Keys.QUESTION_SECONDS] ?: 20).coerceIn(10, 45),
            vibrationEnabled = prefs[Keys.VIBRATION] ?: true,
            reduceEffects = prefs[Keys.REDUCE_EFFECTS] ?: false,
            reduceMotion = prefs[Keys.REDUCE_MOTION] ?: false,
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            playerAge = (prefs[Keys.PLAYER_AGE] ?: 18).coerceIn(6, 99),
            characterAvatarId = prefs[Keys.CHARACTER_AVATAR_ID] ?: "avatar_3d_explorer",
            showPraiseBanner = prefs[Keys.SHOW_PRAISE_BANNER] ?: true
        )
    }

    suspend fun update(transform: (GameSettings) -> GameSettings) {
        context.settingsDataStore.edit { prefs ->
            val current = GameSettings(
                musicEnabled = prefs[Keys.MUSIC] ?: true,
                sfxEnabled = prefs[Keys.SFX] ?: true,
                volume = prefs[Keys.VOLUME] ?: 0.75f,
                questionSeconds = prefs[Keys.QUESTION_SECONDS] ?: 20,
                vibrationEnabled = prefs[Keys.VIBRATION] ?: true,
                reduceEffects = prefs[Keys.REDUCE_EFFECTS] ?: false,
                reduceMotion = prefs[Keys.REDUCE_MOTION] ?: false,
                onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
                playerAge = (prefs[Keys.PLAYER_AGE] ?: 18).coerceIn(6, 99),
                characterAvatarId = prefs[Keys.CHARACTER_AVATAR_ID] ?: "avatar_3d_explorer",
                showPraiseBanner = prefs[Keys.SHOW_PRAISE_BANNER] ?: true
            )
            val next = transform(current)
            prefs[Keys.MUSIC] = next.musicEnabled
            prefs[Keys.SFX] = next.sfxEnabled
            prefs[Keys.VOLUME] = next.volume.coerceIn(0f, 1f)
            prefs[Keys.QUESTION_SECONDS] = next.questionSeconds.coerceIn(10, 45)
            prefs[Keys.VIBRATION] = next.vibrationEnabled
            prefs[Keys.REDUCE_EFFECTS] = next.reduceEffects
            prefs[Keys.REDUCE_MOTION] = next.reduceMotion
            prefs[Keys.ONBOARDING_COMPLETED] = next.onboardingCompleted
            prefs[Keys.PLAYER_AGE] = next.playerAge.coerceIn(6, 99)
            prefs[Keys.CHARACTER_AVATAR_ID] = next.characterAvatarId
            prefs[Keys.SHOW_PRAISE_BANNER] = next.showPraiseBanner
        }
    }

    suspend fun resetDefaults() {
        context.settingsDataStore.edit { prefs ->
            val keptOnboarding = prefs[Keys.ONBOARDING_COMPLETED] ?: false
            val keptAge = prefs[Keys.PLAYER_AGE] ?: 18
            val keptAvatar = prefs[Keys.CHARACTER_AVATAR_ID] ?: "avatar_3d_explorer"
            val keptUsedTexts = prefs[Keys.USED_NORMALIZED_TEXTS] ?: emptySet()
            prefs.clear()
            prefs[Keys.ONBOARDING_COMPLETED] = keptOnboarding
            prefs[Keys.PLAYER_AGE] = keptAge
            prefs[Keys.CHARACTER_AVATAR_ID] = keptAvatar
            if (keptUsedTexts.isNotEmpty()) {
                prefs[Keys.USED_NORMALIZED_TEXTS] = keptUsedTexts
            }
        }
    }

    val usedNormalizedTextsFlow: Flow<Set<String>> = context.settingsDataStore.data.map { prefs ->
        prefs[Keys.USED_NORMALIZED_TEXTS] ?: emptySet()
    }

    suspend fun addUsedNormalizedTexts(newTexts: Set<String>) {
        if (newTexts.isEmpty()) return
        context.settingsDataStore.edit { prefs ->
            val current = prefs[Keys.USED_NORMALIZED_TEXTS] ?: emptySet()
            prefs[Keys.USED_NORMALIZED_TEXTS] = current + newTexts
        }
    }

    suspend fun clearUsedNormalizedTexts() {
        context.settingsDataStore.edit { prefs ->
            prefs.remove(Keys.USED_NORMALIZED_TEXTS)
        }
    }
}

