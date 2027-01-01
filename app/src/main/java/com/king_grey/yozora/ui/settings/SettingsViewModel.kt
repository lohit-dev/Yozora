package com.king_grey.yozora.ui.settings

import com.king_grey.yozora.data.models.CheckEvery
import com.king_grey.yozora.data.models.PictureFit
import com.king_grey.yozora.data.models.PlaybackSpeed
import com.king_grey.yozora.data.models.QuietRange
import com.king_grey.yozora.data.models.SeekStep
import com.king_grey.yozora.data.models.TitleLanguage
import com.king_grey.yozora.data.models.WatchedAt
import com.king_grey.yozora.notifications.NotificationScheduler
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.king_grey.yozora.data.models.AudioLanguage
import com.king_grey.yozora.data.models.DownloadQuality
import com.king_grey.yozora.data.models.SubtitleSize
import com.king_grey.yozora.data.models.SubtitleStyle
import com.king_grey.yozora.data.models.Toggle
import com.king_grey.yozora.data.models.NavStyle
import com.king_grey.yozora.data.models.UserSettings
import com.king_grey.yozora.data.downloads.AnimeDownloadRecord
import com.king_grey.yozora.data.downloads.AnimeDownloadRepository
import com.king_grey.yozora.data.repositories.SettingsRepository
import com.king_grey.yozora.ui.theme.AppFont
import com.king_grey.yozora.ui.theme.AppTheme
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Exposes the saved settings and saves changes. Survives rotation, so the theme never flashes. */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repository: SettingsRepository,
    private val downloadRepository: AnimeDownloadRepository,
    private val scheduler: NotificationScheduler,
) : ViewModel() {

    /** Null until the saved settings are read, so the first frame already has the right theme. */
    val settings: StateFlow<UserSettings?> = repository.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val downloads: StateFlow<List<AnimeDownloadRecord>> = downloadRepository.downloads

    fun removeDownload(id: String) = downloadRepository.remove(id)

    fun retryDownload(record: AnimeDownloadRecord) = downloadRepository.retry(record)

    fun setDownloadPaused(id: String, paused: Boolean) = downloadRepository.setPaused(id, paused)

    fun removeAllDownloads() = downloadRepository.removeAll()

    fun setTheme(theme: AppTheme) {
        viewModelScope.launch { repository.setTheme(theme) }
    }

    fun setFont(font: AppFont) {
        viewModelScope.launch { repository.setFont(font) }
    }

    fun setPosterColors(on: Boolean) {
        viewModelScope.launch { repository.setPosterColors(on) }
    }

    fun setReduceMotion(on: Boolean) {
        viewModelScope.launch { repository.setReduceMotion(on) }
    }

    fun setToggle(toggle: Toggle, on: Boolean) {
        viewModelScope.launch {
            repository.setToggle(toggle, on)
            if (toggle == Toggle.WifiOnly) downloadRepository.setWifiOnly(on)
        }
    }

    fun setAudio(audio: AudioLanguage) {
        viewModelScope.launch { repository.setAudio(audio) }
    }

    fun setSubtitles(style: SubtitleStyle) {
        viewModelScope.launch { repository.setSubtitles(style) }
    }

    fun setSubtitleSize(size: SubtitleSize) {
        viewModelScope.launch { repository.setSubtitleSize(size) }
    }

    fun setDownloadQuality(quality: DownloadQuality) {
        viewModelScope.launch { repository.setDownloadQuality(quality) }
    }

    fun setWatchQuality(quality: DownloadQuality) {
        viewModelScope.launch { repository.setWatchQuality(quality) }
    }

    fun setSourceQuality(sourceId: String, watching: Boolean, quality: DownloadQuality?) {
        viewModelScope.launch { repository.setSourceQuality(sourceId, watching, quality) }
    }

    fun setOnboarded() {
        viewModelScope.launch { repository.setOnboarded() }
    }

    fun setSpeed(speed: PlaybackSpeed) {
        viewModelScope.launch { repository.setSpeed(speed) }
    }

    fun setPictureFit(fit: PictureFit) {
        viewModelScope.launch { repository.setPictureFit(fit) }
    }

    fun setSeekStep(step: SeekStep) {
        viewModelScope.launch { repository.setSeekStep(step) }
    }

    fun setWatchedAt(at: WatchedAt) {
        viewModelScope.launch { repository.setWatchedAt(at) }
    }

    fun setMobileQuality(quality: DownloadQuality?) {
        viewModelScope.launch { repository.setMobileQuality(quality) }
    }

    fun setCheckEvery(every: CheckEvery) {
        viewModelScope.launch {
            repository.setCheckEvery(every)
            scheduler.setInterval(every.hours)
        }
    }

    fun setQuietRange(range: QuietRange) {
        viewModelScope.launch { repository.setQuietRange(range) }
    }

    fun setTitleLanguage(language: TitleLanguage) {
        viewModelScope.launch { repository.setTitleLanguage(language) }
    }

    fun setNavStyle(style: NavStyle) {
        viewModelScope.launch { repository.setNavStyle(style) }
    }
}
