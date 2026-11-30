package com.diu.reader.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.diu.reader.model.AmbientTrack
import com.diu.reader.model.ReaderFont
import com.diu.reader.model.ReaderSettings
import com.diu.reader.model.ReaderTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.diuSettingsDataStore by preferencesDataStore(name = "diu_reader_settings")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val theme = stringPreferencesKey("reader_theme")
        val font = stringPreferencesKey("reader_font")
        val fontSizeSp = floatPreferencesKey("font_size_sp")
        val lineHeightMultiplier = floatPreferencesKey("line_height_multiplier")
        val horizontalMarginDp = intPreferencesKey("horizontal_margin_dp")
        val appBrightness = floatPreferencesKey("app_brightness")
        val extraDimAlpha = floatPreferencesKey("extra_dim_alpha")
        val warmFilterAlpha = floatPreferencesKey("warm_filter_alpha")
        val ambientTrack = stringPreferencesKey("ambient_track")
        val ambientVolume = floatPreferencesKey("ambient_volume")
        val fadeOutEnabled = booleanPreferencesKey("fade_out_enabled")
        val keepScreenOn = booleanPreferencesKey("keep_screen_on")
    }

    val settingsFlow: Flow<ReaderSettings> = context.diuSettingsDataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { prefs -> mapPreferences(prefs) }

    suspend fun update(transform: (ReaderSettings) -> ReaderSettings) {
        context.diuSettingsDataStore.edit { prefs ->
            val current = mapPreferences(prefs)
            val next = transform(current)
            prefs[Keys.theme] = next.theme.name
            prefs[Keys.font] = next.font.name
            prefs[Keys.fontSizeSp] = next.fontSizeSp.coerceIn(15f, 28f)
            prefs[Keys.lineHeightMultiplier] = next.lineHeightMultiplier.coerceIn(1.4f, 2.1f)
            prefs[Keys.horizontalMarginDp] = next.horizontalMarginDp.coerceIn(16, 40)
            prefs[Keys.appBrightness] = if (next.appBrightness < 0f) -1f else next.appBrightness.coerceIn(0.01f, 0.70f)
            prefs[Keys.extraDimAlpha] = next.extraDimAlpha.coerceIn(0f, 0.85f)
            prefs[Keys.warmFilterAlpha] = next.warmFilterAlpha.coerceIn(0f, 0.60f)
            prefs[Keys.ambientTrack] = next.ambientTrack.name
            prefs[Keys.ambientVolume] = next.ambientVolume.coerceIn(0f, 1f)
            prefs[Keys.fadeOutEnabled] = next.fadeOutEnabled
            prefs[Keys.keepScreenOn] = next.keepScreenOn
        }
    }

    private fun mapPreferences(prefs: Preferences): ReaderSettings {
        val defaults = ReaderSettings()
        val theme = prefs[Keys.theme]?.let { name ->
            ReaderTheme.entries.firstOrNull { it.name == name }
        } ?: defaults.theme
        val font = prefs[Keys.font]?.let { name ->
            ReaderFont.entries.firstOrNull { it.name == name }
        } ?: defaults.font
        val track = prefs[Keys.ambientTrack]?.let { name ->
            AmbientTrack.entries.firstOrNull { it.name == name }
        } ?: defaults.ambientTrack

        return ReaderSettings(
            theme = theme,
            font = font,
            fontSizeSp = (prefs[Keys.fontSizeSp] ?: defaults.fontSizeSp).coerceIn(15f, 28f),
            lineHeightMultiplier = (prefs[Keys.lineHeightMultiplier] ?: defaults.lineHeightMultiplier).coerceIn(1.4f, 2.1f),
            horizontalMarginDp = (prefs[Keys.horizontalMarginDp] ?: defaults.horizontalMarginDp).coerceIn(16, 40),
            appBrightness = prefs[Keys.appBrightness] ?: defaults.appBrightness,
            extraDimAlpha = (prefs[Keys.extraDimAlpha] ?: defaults.extraDimAlpha).coerceIn(0f, 0.85f),
            warmFilterAlpha = (prefs[Keys.warmFilterAlpha] ?: defaults.warmFilterAlpha).coerceIn(0f, 0.60f),
            ambientTrack = track,
            ambientVolume = (prefs[Keys.ambientVolume] ?: defaults.ambientVolume).coerceIn(0f, 1f),
            fadeOutEnabled = prefs[Keys.fadeOutEnabled] ?: defaults.fadeOutEnabled,
            keepScreenOn = prefs[Keys.keepScreenOn] ?: defaults.keepScreenOn
        )
    }
}
