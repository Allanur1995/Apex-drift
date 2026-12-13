package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppLanguage
import com.example.model.HudLayoutStyle
import com.example.model.WeatherMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "apex_drift_prefs")

data class UserPreferences(
    val soundEnabled: Boolean = true,
    val musicEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val language: AppLanguage = AppLanguage.TK,
    val weatherMode: WeatherMode = WeatherMode.DYNAMIC,
    val synthTrackIndex: Int = 0,
    val hudLayout: HudLayoutStyle = HudLayoutStyle.DIGITAL_GAUGE,
    val ghostEnabled: Boolean = true
)

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val SOUND = booleanPreferencesKey("sound_enabled")
        val MUSIC = booleanPreferencesKey("music_enabled")
        val HAPTICS = booleanPreferencesKey("haptics_enabled")
        val LANGUAGE = stringPreferencesKey("language_code")
        val WEATHER = stringPreferencesKey("weather_mode")
        val TRACK = stringPreferencesKey("synth_track_index")
        val HUD_LAYOUT = stringPreferencesKey("hud_layout_style")
        val GHOST_ENABLED = booleanPreferencesKey("ghost_racer_enabled")
    }

    val preferences: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val langCode = prefs[Keys.LANGUAGE] ?: AppLanguage.TK.code
        val lang = AppLanguage.entries.firstOrNull { it.code == langCode } ?: AppLanguage.TK
        val weatherId = prefs[Keys.WEATHER] ?: WeatherMode.DYNAMIC.id
        val weather = WeatherMode.entries.firstOrNull { it.id == weatherId } ?: WeatherMode.DYNAMIC
        val trackIdx = prefs[Keys.TRACK]?.toIntOrNull()?.coerceIn(0, 2) ?: 0
        val hudId = prefs[Keys.HUD_LAYOUT] ?: HudLayoutStyle.DIGITAL_GAUGE.id
        UserPreferences(
            soundEnabled = prefs[Keys.SOUND] ?: true,
            musicEnabled = prefs[Keys.MUSIC] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS] ?: true,
            language = lang,
            weatherMode = weather,
            synthTrackIndex = trackIdx,
            hudLayout = HudLayoutStyle.byId(hudId),
            ghostEnabled = prefs[Keys.GHOST_ENABLED] ?: true
        )
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SOUND] = enabled }
    }

    suspend fun setMusicEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.MUSIC] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HAPTICS] = enabled }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setWeatherMode(weatherMode: WeatherMode) {
        context.dataStore.edit { it[Keys.WEATHER] = weatherMode.id }
    }

    suspend fun setSynthTrackIndex(index: Int) {
        context.dataStore.edit { it[Keys.TRACK] = index.coerceIn(0, 2).toString() }
    }

    suspend fun setHudLayout(style: HudLayoutStyle) {
        context.dataStore.edit { it[Keys.HUD_LAYOUT] = style.id }
    }

    suspend fun setGhostEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.GHOST_ENABLED] = enabled }
    }
}
