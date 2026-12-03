package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.RemoteLayoutMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "smart_remote_prefs")

enum class ThemeMode(val label: String) {
    AMOLED_DARK("Dark AMOLED"),
    DARK("Slate Dark"),
    LIGHT("Light")
}

enum class AccentPreset(val label: String, val hex: Long) {
    CYAN("Cyan", 0xFF00E5FF),
    BLUE("Blue", 0xFF2979FF),
    PURPLE("Purple", 0xFF7C4DFF),
    GREEN("Green", 0xFF00E676),
    RED("Red", 0xFFFF1744),
    ORANGE("Orange", 0xFFFF9100),
    PINK("Pink", 0xFFFF4081)
}

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.AMOLED_DARK,
    val accentPreset: AccentPreset = AccentPreset.CYAN,
    val soundEnabled: Boolean = true,
    val soundVolume: Float = 0.75f,
    val vibrationEnabled: Boolean = true,
    val animationsEnabled: Boolean = true,
    val buttonGlowEnabled: Boolean = true,
    val offlineModeForced: Boolean = false,
    val dataSaverEnabled: Boolean = false,
    val wifiOnlyDownloads: Boolean = true,
    val autoReconnect: Boolean = true,
    val batteryOptimizationMode: Boolean = false,
    val selectedLayout: RemoteLayoutMode = RemoteLayoutMode.CLASSIC,
    val onboardingSeen: Boolean = false
)

class PreferencesManager(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_PRESET = stringPreferencesKey("accent_preset")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val SOUND_VOLUME = floatPreferencesKey("sound_volume")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val ANIMATIONS_ENABLED = booleanPreferencesKey("animations_enabled")
        val BUTTON_GLOW_ENABLED = booleanPreferencesKey("button_glow_enabled")
        val OFFLINE_MODE_FORCED = booleanPreferencesKey("offline_mode_forced")
        val DATA_SAVER_ENABLED = booleanPreferencesKey("data_saver_enabled")
        val WIFI_ONLY_DOWNLOADS = booleanPreferencesKey("wifi_only_downloads")
        val AUTO_RECONNECT = booleanPreferencesKey("auto_reconnect")
        val BATTERY_OPTIMIZATION = booleanPreferencesKey("battery_optimization")
        val SELECTED_LAYOUT = stringPreferencesKey("selected_layout")
        val ONBOARDING_SEEN = booleanPreferencesKey("onboarding_seen")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.AMOLED_DARK,
            accentPreset = prefs[Keys.ACCENT_PRESET]?.let { runCatching { AccentPreset.valueOf(it) }.getOrNull() } ?: AccentPreset.CYAN,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            soundVolume = prefs[Keys.SOUND_VOLUME] ?: 0.75f,
            vibrationEnabled = prefs[Keys.VIBRATION_ENABLED] ?: true,
            animationsEnabled = prefs[Keys.ANIMATIONS_ENABLED] ?: true,
            buttonGlowEnabled = prefs[Keys.BUTTON_GLOW_ENABLED] ?: true,
            offlineModeForced = prefs[Keys.OFFLINE_MODE_FORCED] ?: false,
            dataSaverEnabled = prefs[Keys.DATA_SAVER_ENABLED] ?: false,
            wifiOnlyDownloads = prefs[Keys.WIFI_ONLY_DOWNLOADS] ?: true,
            autoReconnect = prefs[Keys.AUTO_RECONNECT] ?: true,
            batteryOptimizationMode = prefs[Keys.BATTERY_OPTIMIZATION] ?: false,
            selectedLayout = prefs[Keys.SELECTED_LAYOUT]?.let { runCatching { RemoteLayoutMode.valueOf(it) }.getOrNull() } ?: RemoteLayoutMode.CLASSIC,
            onboardingSeen = prefs[Keys.ONBOARDING_SEEN] ?: false
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) = context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    suspend fun setAccentPreset(preset: AccentPreset) = context.dataStore.edit { it[Keys.ACCENT_PRESET] = preset.name }
    suspend fun setSoundEnabled(enabled: Boolean) = context.dataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    suspend fun setSoundVolume(volume: Float) = context.dataStore.edit { it[Keys.SOUND_VOLUME] = volume.coerceIn(0f, 1f) }
    suspend fun setVibrationEnabled(enabled: Boolean) = context.dataStore.edit { it[Keys.VIBRATION_ENABLED] = enabled }
    suspend fun setAnimationsEnabled(enabled: Boolean) = context.dataStore.edit { it[Keys.ANIMATIONS_ENABLED] = enabled }
    suspend fun setButtonGlowEnabled(enabled: Boolean) = context.dataStore.edit { it[Keys.BUTTON_GLOW_ENABLED] = enabled }
    suspend fun setOfflineModeForced(forced: Boolean) = context.dataStore.edit { it[Keys.OFFLINE_MODE_FORCED] = forced }
    suspend fun setDataSaverEnabled(enabled: Boolean) = context.dataStore.edit { it[Keys.DATA_SAVER_ENABLED] = enabled }
    suspend fun setWifiOnlyDownloads(wifiOnly: Boolean) = context.dataStore.edit { it[Keys.WIFI_ONLY_DOWNLOADS] = wifiOnly }
    suspend fun setAutoReconnect(enabled: Boolean) = context.dataStore.edit { it[Keys.AUTO_RECONNECT] = enabled }
    suspend fun setBatteryOptimizationMode(enabled: Boolean) = context.dataStore.edit { it[Keys.BATTERY_OPTIMIZATION] = enabled }
    suspend fun setSelectedLayout(layout: RemoteLayoutMode) = context.dataStore.edit { it[Keys.SELECTED_LAYOUT] = layout.name }
    suspend fun setOnboardingSeen(seen: Boolean) = context.dataStore.edit { it[Keys.ONBOARDING_SEEN] = seen }
}
