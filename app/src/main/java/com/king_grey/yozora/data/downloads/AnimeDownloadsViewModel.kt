package com.king_grey.yozora.data.downloads

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.king_grey.yozora.data.models.AnimeVideo
import com.king_grey.yozora.data.models.UserSettings
import com.king_grey.yozora.data.models.Toggle
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class AnimeDownloadsViewModel @Inject constructor(
    private val repository: AnimeDownloadRepository,
    settingsRepository: com.king_grey.yozora.data.repositories.SettingsRepository,
) : ViewModel() {
    val downloads = repository.downloads.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val settings = settingsRepository.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserSettings())

    fun cacheDataSourceFactory(video: AnimeVideo) = repository.cacheDataSourceFactory(video.headers)

    fun removeDownload(id: String) = repository.remove(id)

    fun removeLater(id: String) = repository.removeLater(id)

    fun undoRemove(id: String) = repository.undoRemove(id)

    fun removeAll() = repository.removeAll()

    fun setPaused(id: String, paused: Boolean) = repository.setPaused(id, paused)

    fun retry(record: AnimeDownloadRecord) = repository.retry(record)

    fun onPlaybackCompleted(downloadId: String?) {
        if (downloadId != null && settings.value.isOn(Toggle.RemoveWatched)) repository.markWatched(downloadId)
    }
}
