package com.king_grey.yozora.data.repositories

import com.king_grey.yozora.data.models.CheckEvery
import com.king_grey.yozora.data.models.CurrentSettings
import com.king_grey.yozora.data.models.PictureFit
import com.king_grey.yozora.data.models.PlaybackSpeed
import com.king_grey.yozora.data.models.QuietRange
import com.king_grey.yozora.data.models.SeekStep
import com.king_grey.yozora.data.models.TitleLanguage
import com.king_grey.yozora.data.models.WatchedAt
import kotlinx.coroutines.flow.onEach
import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.king_grey.yozora.data.models.AudioLanguage
import com.king_grey.yozora.data.models.DownloadQuality
import com.king_grey.yozora.data.models.SubtitleSize
import com.king_grey.yozora.data.models.SubtitleStyle
import com.king_grey.yozora.data.models.Toggle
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
                navStyle = prefs[Keys.NavStyle].toEnumOr(NavStyle.Material3),
                font = prefs[Keys.Font].toEnumOr(AppFont.System),
                posterColors = prefs[Keys.PosterColors] ?: true,
                reduceMotion = prefs[Keys.ReduceMotion] ?: false,
                toggles = Toggle.entries.associateWith { prefs[booleanPreferencesKey(it.key)] ?: it.default },
                audio = prefs[Keys.Audio].toEnumOr(AudioLanguage.Japanese),
                subtitles = prefs[Keys.Subtitles].toEnumOr(SubtitleStyle.Outline),
                subtitleSize = prefs[Keys.SubtitleSize].toEnumOr(SubtitleSize.Medium),
                downloadQuality = prefs[Keys.Quality].toEnumOr(DownloadQuality.High),
                watchQuality = prefs[Keys.WatchQuality].toEnumOr(DownloadQuality.Best),
                sourceWatchQuality = prefs.qualities(WatchPrefix),
                sourceDownloadQuality = prefs.qualities(DownloadPrefix),
                onboarded = prefs[Keys.Onboarded] ?: false,
                speed = prefs[Keys.Speed].toEnumOr(PlaybackSpeed.Normal),
                pictureFit = prefs[Keys.Fit].toEnumOr(PictureFit.Fit),
                seekStep = prefs[Keys.Seek].toEnumOr(SeekStep.Ten),
                watchedAt = prefs[Keys.Watched].toEnumOr(WatchedAt.P90),
                mobileQuality = DownloadQuality.entries.firstOrNull { it.name == prefs[Keys.MobileQuality] },
                checkEvery = prefs[Keys.Check].toEnumOr(CheckEvery.Hourly),
                quietRange = prefs[Keys.Quiet].toEnumOr(QuietRange.Night),
                titleLanguage = prefs[Keys.Titles].toEnumOr(TitleLanguage.English),
            )
        }
        .onEach { CurrentSettings.value = it }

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

    suspend fun setReduceMotion(on: Boolean) {
        store.edit { it[Keys.ReduceMotion] = on }
    }

    suspend fun setToggle(toggle: Toggle, on: Boolean) {
        store.edit { it[booleanPreferencesKey(toggle.key)] = on }
    }

    suspend fun setAudio(audio: AudioLanguage) {
        store.edit { it[Keys.Audio] = audio.name }
    }

    suspend fun setSubtitles(style: SubtitleStyle) {
        store.edit { it[Keys.Subtitles] = style.name }
    }

    suspend fun setSubtitleSize(size: SubtitleSize) {
        store.edit { it[Keys.SubtitleSize] = size.name }
    }

    suspend fun setDownloadQuality(quality: DownloadQuality) {
        store.edit { it[Keys.Quality] = quality.name }
    }

    suspend fun setWatchQuality(quality: DownloadQuality) {
        store.edit { it[Keys.WatchQuality] = quality.name }
    }

    suspend fun setSpeed(speed: PlaybackSpeed) {
        store.edit { it[Keys.Speed] = speed.name }
    }

    suspend fun setPictureFit(fit: PictureFit) {
        store.edit { it[Keys.Fit] = fit.name }
    }

    suspend fun setSeekStep(step: SeekStep) {
        store.edit { it[Keys.Seek] = step.name }
    }

    suspend fun setWatchedAt(at: WatchedAt) {
        store.edit { it[Keys.Watched] = at.name }
    }

    /** Null is the same as on Wi-Fi. */
    suspend fun setMobileQuality(quality: DownloadQuality?) {
        store.edit { if (quality == null) it.remove(Keys.MobileQuality) else it[Keys.MobileQuality] = quality.name }
    }

    suspend fun setCheckEvery(every: CheckEvery) {
        store.edit { it[Keys.Check] = every.name }
    }

    suspend fun setQuietRange(range: QuietRange) {
        store.edit { it[Keys.Quiet] = range.name }
    }

    suspend fun setTitleLanguage(language: TitleLanguage) {
        store.edit { it[Keys.Titles] = language.name }
    }

    /** Null goes back to the general setting. */
    suspend fun setSourceQuality(sourceId: String, watching: Boolean, quality: DownloadQuality?) {
        val key = stringPreferencesKey((if (watching) WatchPrefix else DownloadPrefix) + sourceId)
        store.edit { if (quality == null) it.remove(key) else it[key] = quality.name }
    }

    private fun Preferences.qualities(prefix: String): Map<String, DownloadQuality> = asMap().entries
        .filter { it.key.name.startsWith(prefix) }
        .mapNotNull { (key, value) ->
            DownloadQuality.entries.firstOrNull { it.name == value }?.let { key.name.removePrefix(prefix) to it }
        }
        .toMap()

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
        val ReduceMotion = booleanPreferencesKey("reduce_motion")
        val Audio = stringPreferencesKey("default_audio")
        val Subtitles = stringPreferencesKey("subtitle_style")
        val SubtitleSize = stringPreferencesKey("subtitle_size")
        val Quality = stringPreferencesKey("download_quality")
        val WatchQuality = stringPreferencesKey("watch_quality")
        val Recent = stringPreferencesKey("recent_searches")
        val Speed = stringPreferencesKey("playback_speed")
        val Fit = stringPreferencesKey("picture_fit")
        val Seek = stringPreferencesKey("seek_step")
        val Watched = stringPreferencesKey("watched_at")
        val MobileQuality = stringPreferencesKey("mobile_quality")
        val Check = stringPreferencesKey("check_every")
        val Quiet = stringPreferencesKey("quiet_range")
        val Titles = stringPreferencesKey("title_language")
    }

    private companion object {
        const val MaxRecent = 8
        const val WatchPrefix = "source_watch_quality:"
        const val DownloadPrefix = "source_download_quality:"
    }
}
