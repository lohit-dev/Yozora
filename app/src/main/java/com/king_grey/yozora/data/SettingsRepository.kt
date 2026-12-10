package com.king_grey.yozora.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.king_grey.yozora.ui.theme.AppTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

/** Everything the user can change in Settings. Add new options here with a default. */
data class UserSettings(
    val theme: AppTheme = AppTheme.Black,
    val navStyle: NavStyle = NavStyle.Flat,
)

private val Context.settingsStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

/** Reads and writes [UserSettings]. Enums are stored by name, so a removed option falls back to its default. */
class SettingsRepository(context: Context) {
    private val store = context.applicationContext.settingsStore

    val settings: Flow<UserSettings> = store.data
        // An unreadable file must not crash the app: fall back to the defaults.
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { prefs ->
            UserSettings(
                theme = prefs[Keys.Theme].toEnumOr(AppTheme.Black),
                navStyle = prefs[Keys.NavStyle].toEnumOr(NavStyle.Flat),
            )
        }

    suspend fun setTheme(theme: AppTheme) {
        store.edit { it[Keys.Theme] = theme.name }
    }

    suspend fun setNavStyle(style: NavStyle) {
        store.edit { it[Keys.NavStyle] = style.name }
    }

    private object Keys {
        val Theme = stringPreferencesKey("theme")
        val NavStyle = stringPreferencesKey("nav_style")
    }
}

/** The enum whose name matches this string, or [default] when missing or unknown. */
internal inline fun <reified E : Enum<E>> String?.toEnumOr(default: E): E =
    enumValues<E>().firstOrNull { it.name == this } ?: default
