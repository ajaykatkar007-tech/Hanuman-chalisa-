package com.example.data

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
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Context.bhaktiDataStore: DataStore<Preferences> by preferencesDataStore(name = "bhaktinaad_prefs")

data class UserPreferences(
    val favoriteIds: Set<String> = emptySet(),
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val lyricsFontScale: Float = 1.0f,
    val showMarathiMeaning: Boolean = true,
    val tanpuraEnabled: Boolean = true,
    val tanpuraVolume: Float = 0.35f,
    val bellEnabled: Boolean = true,
    val speechRate: Float = 0.90f,
    val lastTrackId: String? = null,
    val lastVerseIndex: Int = 0,
    val totalJaapCount: Int = 0,
    val todayJaapCount: Int = 0,
    val jaapTarget: Int = 108,
    val customAudioByTrack: Map<String, Pair<String, String>> = emptyMap()
)

class UserPreferencesStore(private val context: Context) {

    private object Keys {
        val FAVORITES = stringSetPreferencesKey("favorite_ids")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val FONT_SCALE = floatPreferencesKey("lyrics_font_scale")
        val SHOW_MEANING = booleanPreferencesKey("show_marathi_meaning")
        val TANPURA_ENABLED = booleanPreferencesKey("tanpura_enabled")
        val TANPURA_VOLUME = floatPreferencesKey("tanpura_volume")
        val BELL_ENABLED = booleanPreferencesKey("bell_enabled")
        val SPEECH_RATE = floatPreferencesKey("speech_rate")
        val LAST_TRACK_ID = stringPreferencesKey("last_track_id")
        val LAST_VERSE_INDEX = intPreferencesKey("last_verse_index")
        val TOTAL_JAAP = intPreferencesKey("total_jaap_count")
        val TODAY_JAAP = intPreferencesKey("today_jaap_count")
        val TODAY_JAAP_DATE = stringPreferencesKey("today_jaap_date")
        val JAAP_TARGET = intPreferencesKey("jaap_target")
        val CUSTOM_AUDIO_ENTRIES = stringSetPreferencesKey("custom_audio_entries")
    }

    private fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    val preferencesFlow: Flow<UserPreferences> = context.bhaktiDataStore.data.map { prefs ->
        val storedDate = prefs[Keys.TODAY_JAAP_DATE]
        val isToday = storedDate == todayKey()
        val themeName = prefs[Keys.THEME_MODE] ?: AppThemeMode.SYSTEM.name
        val theme = AppThemeMode.entries.firstOrNull { it.name == themeName } ?: AppThemeMode.SYSTEM

        val customAudioMap = buildMap<String, Pair<String, String>> {
            prefs[Keys.CUSTOM_AUDIO_ENTRIES].orEmpty().forEach { encoded ->
                val parts = encoded.split("||", limit = 3)
                if (parts.size == 3) {
                    put(parts[0], parts[1] to parts[2])
                }
            }
        }

        UserPreferences(
            favoriteIds = prefs[Keys.FAVORITES].orEmpty(),
            themeMode = theme,
            lyricsFontScale = (prefs[Keys.FONT_SCALE] ?: 1.0f).coerceIn(0.85f, 1.45f),
            showMarathiMeaning = prefs[Keys.SHOW_MEANING] ?: true,
            tanpuraEnabled = prefs[Keys.TANPURA_ENABLED] ?: false,
            tanpuraVolume = (prefs[Keys.TANPURA_VOLUME] ?: 0.30f).coerceIn(0f, 1f),
            bellEnabled = prefs[Keys.BELL_ENABLED] ?: true,
            speechRate = (prefs[Keys.SPEECH_RATE] ?: 1.0f).coerceIn(0.65f, 1.4f),
            lastTrackId = prefs[Keys.LAST_TRACK_ID],
            lastVerseIndex = prefs[Keys.LAST_VERSE_INDEX] ?: 0,
            totalJaapCount = prefs[Keys.TOTAL_JAAP] ?: 0,
            todayJaapCount = if (isToday) (prefs[Keys.TODAY_JAAP] ?: 0) else 0,
            jaapTarget = prefs[Keys.JAAP_TARGET] ?: 108,
            customAudioByTrack = customAudioMap
        )
    }

    suspend fun toggleFavorite(trackId: String) {
        context.bhaktiDataStore.edit { prefs ->
            val current = prefs[Keys.FAVORITES].orEmpty().toMutableSet()
            if (!current.add(trackId)) current.remove(trackId)
            prefs[Keys.FAVORITES] = current
        }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.bhaktiDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun setFontScale(scale: Float) {
        context.bhaktiDataStore.edit { prefs ->
            prefs[Keys.FONT_SCALE] = scale.coerceIn(0.85f, 1.45f)
        }
    }

    suspend fun setShowMeaning(show: Boolean) {
        context.bhaktiDataStore.edit { prefs ->
            prefs[Keys.SHOW_MEANING] = show
        }
    }

    suspend fun setTanpura(enabled: Boolean, volume: Float) {
        context.bhaktiDataStore.edit { prefs ->
            prefs[Keys.TANPURA_ENABLED] = enabled
            prefs[Keys.TANPURA_VOLUME] = volume.coerceIn(0f, 1f)
        }
    }

    suspend fun setBellEnabled(enabled: Boolean) {
        context.bhaktiDataStore.edit { prefs ->
            prefs[Keys.BELL_ENABLED] = enabled
        }
    }

    suspend fun setSpeechRate(rate: Float) {
        context.bhaktiDataStore.edit { prefs ->
            prefs[Keys.SPEECH_RATE] = rate.coerceIn(0.65f, 1.4f)
        }
    }

    suspend fun saveLastPlayed(trackId: String, verseIndex: Int) {
        context.bhaktiDataStore.edit { prefs ->
            prefs[Keys.LAST_TRACK_ID] = trackId
            prefs[Keys.LAST_VERSE_INDEX] = verseIndex
        }
    }

    suspend fun incrementJaap(by: Int = 1) {
        val today = todayKey()
        context.bhaktiDataStore.edit { prefs ->
            val prevDate = prefs[Keys.TODAY_JAAP_DATE]
            val prevToday = if (prevDate == today) (prefs[Keys.TODAY_JAAP] ?: 0) else 0
            prefs[Keys.TODAY_JAAP_DATE] = today
            prefs[Keys.TODAY_JAAP] = prevToday + by
            prefs[Keys.TOTAL_JAAP] = (prefs[Keys.TOTAL_JAAP] ?: 0) + by
        }
    }

    suspend fun setJaapTarget(target: Int) {
        context.bhaktiDataStore.edit { prefs ->
            prefs[Keys.JAAP_TARGET] = target
        }
    }

    suspend fun saveCustomAudioForTrack(trackId: String, uri: String, displayName: String) {
        context.bhaktiDataStore.edit { prefs ->
            val updated = prefs[Keys.CUSTOM_AUDIO_ENTRIES].orEmpty()
                .filterNot { it.startsWith("$trackId||") }
                .toMutableSet()
            updated.add("$trackId||$uri||$displayName")
            prefs[Keys.CUSTOM_AUDIO_ENTRIES] = updated
        }
    }

    suspend fun removeCustomAudioForTrack(trackId: String) {
        context.bhaktiDataStore.edit { prefs ->
            val updated = prefs[Keys.CUSTOM_AUDIO_ENTRIES].orEmpty()
                .filterNot { it.startsWith("$trackId||") }
                .toSet()
            prefs[Keys.CUSTOM_AUDIO_ENTRIES] = updated
        }
    }
}
