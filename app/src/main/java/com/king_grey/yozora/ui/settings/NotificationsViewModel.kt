package com.king_grey.yozora.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.king_grey.yozora.data.models.AppNotification
import com.king_grey.yozora.data.repositories.NotificationRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class NotificationsViewModel @Inject constructor(repository: NotificationRepository) : ViewModel() {
    /** Null while the saved list is being read, so the empty message does not flash. */
    val feed: StateFlow<List<AppNotification>?> =
        repository.feed.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}
