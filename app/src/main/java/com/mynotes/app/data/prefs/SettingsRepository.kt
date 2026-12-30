package com.mynotes.app.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.mynotes.app.data.model.AppLanguage
import com.mynotes.app.data.model.AppSettings
import com.mynotes.app.data.model.DarkTone
import com.mynotes.app.data.model.LightTone
import com.mynotes.app.data.model.SortOrder
import com.mynotes.app.data.model.ThemeMode
import com.mynotes.app.data.model.ViewMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.security.MessageDigest

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "mynotes_settings")

object PinHasher {
    fun hash(pin: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest("$pin|mynotes-v1-salt".toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun verify(pin: String, storedHash: String): Boolean {
        if (storedHash.isEmpty()) return false
        return hash(pin) == storedHash
    }
}

class SettingsRepository(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LIGHT_TONE = stringPreferencesKey("light_tone")
        val DARK_TONE = stringPreferencesKey("dark_tone")
        val FONT_SIZE_SP = intPreferencesKey("font_size_sp")
        val VIEW_MODE = stringPreferencesKey("view_mode")
        val SORT_ORDER = stringPreferencesKey("sort_order")
        val CONFIRM_EXIT = booleanPreferencesKey("confirm_exit")
        val LOCK_PIN_HASH = stringPreferencesKey("lock_pin_hash")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            language = AppLanguage.from(prefs[Keys.LANGUAGE] ?: "ar"),
            themeMode = ThemeMode.from(prefs[Keys.THEME_MODE] ?: "dark"),
            lightTone = LightTone.from(prefs[Keys.LIGHT_TONE] ?: "paper"),
            darkTone = DarkTone.from(prefs[Keys.DARK_TONE] ?: "gray"),
            fontSizeSp = (prefs[Keys.FONT_SIZE_SP] ?: 16).coerceIn(12, 32),
            viewMode = ViewMode.from(prefs[Keys.VIEW_MODE] ?: "grid"),
            sortOrder = SortOrder.from(prefs[Keys.SORT_ORDER] ?: "mod"),
            confirmExit = prefs[Keys.CONFIRM_EXIT] ?: false,
            lockPinHash = prefs[Keys.LOCK_PIN_HASH] ?: ""
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language.key }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.key }
    }

    suspend fun setLightTone(tone: LightTone) {
        context.dataStore.edit { it[Keys.LIGHT_TONE] = tone.key }
    }

    suspend fun setDarkTone(tone: DarkTone) {
        context.dataStore.edit { it[Keys.DARK_TONE] = tone.key }
    }

    suspend fun setFontSize(sizeSp: Int) {
        context.dataStore.edit { it[Keys.FONT_SIZE_SP] = sizeSp.coerceIn(12, 32) }
    }

    suspend fun setViewMode(mode: ViewMode) {
        context.dataStore.edit { it[Keys.VIEW_MODE] = mode.key }
    }

    suspend fun setSortOrder(order: SortOrder) {
        context.dataStore.edit { it[Keys.SORT_ORDER] = order.key }
    }

    suspend fun setConfirmExit(confirm: Boolean) {
        context.dataStore.edit { it[Keys.CONFIRM_EXIT] = confirm }
    }

    suspend fun setLockPin(pin: String) {
        context.dataStore.edit {
            it[Keys.LOCK_PIN_HASH] = if (pin.isEmpty()) "" else PinHasher.hash(pin)
        }
    }
}
