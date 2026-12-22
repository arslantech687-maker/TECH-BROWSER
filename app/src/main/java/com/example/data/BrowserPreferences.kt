package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.ToolsCatalog
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.devPulseDataStore by preferencesDataStore(name = "devpulse_prefs")

data class BrowserSettingsSnapshot(
    val toggles: Map<String, Boolean> = ToolsCatalog.defaultToggleMap(),
    val customUserAgent: String = "",
    val textZoomPercent: Int = 100,
    val spoofLat: Double = 37.7749,
    val spoofLng: Double = -122.4194,
    val spoofEnabled: Boolean = false,
    val googleHintEmail: String = "",
    val darkUiMode: Boolean = true,
)

class BrowserPreferences(private val context: Context) {
    private val keyCustomUa = stringPreferencesKey("custom_ua")
    private val keyTextZoom = intPreferencesKey("text_zoom")
    private val keySpoofLat = doublePreferencesKey("spoof_lat")
    private val keySpoofLng = doublePreferencesKey("spoof_lng")
    private val keySpoofEnabled = booleanPreferencesKey("spoof_enabled")
    private val keyGoogleHint = stringPreferencesKey("google_hint_email")
    private val keyDarkUi = booleanPreferencesKey("dark_ui_mode")

    private fun toggleKey(id: String) = booleanPreferencesKey("toggle_$id")

    val settingsFlow: Flow<BrowserSettingsSnapshot> = context.devPulseDataStore.data.map { prefs ->
        val defaults = ToolsCatalog.defaultToggleMap()
        val resolvedToggles = defaults.mapValues { (id, defVal) ->
            prefs[toggleKey(id)] ?: defVal
        }
        BrowserSettingsSnapshot(
            toggles = resolvedToggles,
            customUserAgent = prefs[keyCustomUa].orEmpty(),
            textZoomPercent = prefs[keyTextZoom] ?: 100,
            spoofLat = prefs[keySpoofLat] ?: 37.7749,
            spoofLng = prefs[keySpoofLng] ?: -122.4194,
            spoofEnabled = prefs[keySpoofEnabled] ?: false,
            googleHintEmail = prefs[keyGoogleHint].orEmpty(),
            darkUiMode = prefs[keyDarkUi] ?: true,
        )
    }

    suspend fun setToggle(id: String, enabled: Boolean) {
        context.devPulseDataStore.edit { prefs ->
            prefs[toggleKey(id)] = enabled
        }
    }

    suspend fun setCustomUserAgent(ua: String) {
        context.devPulseDataStore.edit { prefs ->
            prefs[keyCustomUa] = ua.trim()
        }
    }

    suspend fun setTextZoom(percent: Int) {
        context.devPulseDataStore.edit { prefs ->
            prefs[keyTextZoom] = percent.coerceIn(50, 200)
        }
    }

    suspend fun setLocationSpoof(enabled: Boolean, lat: Double, lng: Double) {
        context.devPulseDataStore.edit { prefs ->
            prefs[keySpoofEnabled] = enabled
            prefs[keySpoofLat] = lat.coerceIn(-90.0, 90.0)
            prefs[keySpoofLng] = lng.coerceIn(-180.0, 180.0)
        }
    }

    suspend fun setGoogleHintEmail(email: String) {
        context.devPulseDataStore.edit { prefs ->
            prefs[keyGoogleHint] = email.trim()
        }
    }

    suspend fun setDarkUiMode(enabled: Boolean) {
        context.devPulseDataStore.edit { prefs ->
            prefs[keyDarkUi] = enabled
        }
    }
}
