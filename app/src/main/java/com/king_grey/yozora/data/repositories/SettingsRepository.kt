package com.king_grey.yozora.data.repositories

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.king_grey.yozora.data.models.NavStyle
import com.king_grey.yozora.data.models.UserSettings
import com.king_grey.yozora.ui.theme.AppFont
import com.king_grey.yozora.ui.theme.AppTheme
import com.king_grey.yozora.utils.toEnumOr
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.settingsStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

/** Reads and writes [UserSettings]. Enums are stored by name, so a removed option falls back to its default. */
@Singleton
class SettingsRepository @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val store = context.applicationContext.settingsStore

    val settings: Flow<UserSettings> = store.data
        // An unreadable file must not crash the app: fall back to the defaults.
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { prefs ->
            UserSettings(
                theme = prefs[Keys.Theme].toEnumOr(AppTheme.Black),
                navStyle = prefs[Keys.NavStyle].toEnumOr(NavStyle.Flat),
                font = prefs[Keys.Font].toEnumOr(AppFont.Geist),
                posterColors = prefs[Keys.PosterColors] ?: true,
                onboarded = prefs[Keys.Onboarded] ?: false,
            )
        }

    suspend fun setTheme(theme: AppTheme) {
        store.edit { it[Keys.Theme] = theme.name }
    }

    suspend fun setNavStyle(style: NavStyle) {
        store.edit { it[Keys.NavStyle] = style.name }
    }

    suspend fun setFont(font: AppFont) {
        store.edit { it[Keys.Font] = font.name }
    }

    suspend fun setPosterColors(on: Boolean) {
        store.edit { it[Keys.PosterColors] = on }
    }

    /** What the user searched for last, newest first. */
    val recentSearches: Flow<List<String>> = store.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { prefs -> prefs[Keys.Recent].orEmpty().split('\n').filter { it.isNotBlank() } }

    /** Remembers [text] at the top of the recent searches (the same words again move it up, not twice). */
    suspend fun addRecentSearch(text: String) {
        val clean = text.trim().replace('\n', ' ')
        if (clean.isEmpty()) return
        store.edit { prefs ->
            val current = prefs[Keys.Recent].orEmpty().split('\n').filter { it.isNotBlank() }
            prefs[Keys.Recent] = (listOf(clean) + current.filterNot { it.equals(clean, ignoreCase = true) }).take(MaxRecent).joinToString("\n")
        }
    }

    suspend fun clearRecentSearches() {
        store.edit { it.remove(Keys.Recent) }
    }

    suspend fun setOnboarded() {
        store.edit { it[Keys.Onboarded] = true }
    }

    private object Keys {
        val Theme = stringPreferencesKey("theme")
        val NavStyle = stringPreferencesKey("nav_style")
        val Font = stringPreferencesKey("font")
        val Onboarded = booleanPreferencesKey("onboarded")
        val PosterColors = booleanPreferencesKey("poster_colors")
        val Recent = stringPreferencesKey("recent_searches")
    }

    private companion object {
        const val MaxRecent = 8
    }
}
