package com.king_grey.yozora.data.models

import com.king_grey.yozora.ui.theme.AppFont
import com.king_grey.yozora.ui.theme.AppTheme

/** Everything the user can change in Settings. Add new options here with a default. */
data class UserSettings(
    val theme: AppTheme = AppTheme.Black,
    val navStyle: NavStyle = NavStyle.Material3,
    val font: AppFont = AppFont.System,
    /** A show's page takes its colours from the poster, instead of the app theme. */
    val posterColors: Boolean = true,
    /** Screens fade instead of sliding, and content appears without rising in. */
    val reduceMotion: Boolean = false,
    val toggles: Map<Toggle, Boolean> = emptyMap(),
    val audio: AudioLanguage = AudioLanguage.Japanese,
    val subtitles: SubtitleStyle = SubtitleStyle.Outline,
    val subtitleSize: SubtitleSize = SubtitleSize.Medium,
    val downloadQuality: DownloadQuality = DownloadQuality.High,
    val watchQuality: DownloadQuality = DownloadQuality.Best,
    /** Set on one source, in place of [watchQuality] and [downloadQuality]. Keyed by source id. */
    val sourceWatchQuality: Map<String, DownloadQuality> = emptyMap(),
    val sourceDownloadQuality: Map<String, DownloadQuality> = emptyMap(),
    /** Set once the user has picked "Continue with AniList" or "Skip", so onboarding is not shown again. */
    val onboarded: Boolean = false,
    val speed: PlaybackSpeed = PlaybackSpeed.Normal,
    val pictureFit: PictureFit = PictureFit.Fit,
    val seekStep: SeekStep = SeekStep.Ten,
    val watchedAt: WatchedAt = WatchedAt.P90,
    /** Null streams on mobile data the same as on Wi-Fi. */
    val mobileQuality: DownloadQuality? = null,
    val checkEvery: CheckEvery = CheckEvery.Hourly,
    val quietRange: QuietRange = QuietRange.Night,
    val titleLanguage: TitleLanguage = TitleLanguage.English,
) {
    /** On [mobileData] the mobile setting, if one is chosen, comes before the source's own. */
    fun watchQualityFor(sourceId: String?, mobileData: Boolean = false): DownloadQuality =
        mobileQuality?.takeIf { mobileData } ?: sourceWatchQuality[sourceId] ?: watchQuality

    fun downloadQualityFor(sourceId: String?): DownloadQuality = sourceDownloadQuality[sourceId] ?: downloadQuality

    fun isOn(toggle: Toggle): Boolean = toggles[toggle] ?: toggle.default
}
