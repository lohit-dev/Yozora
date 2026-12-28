package com.king_grey.yozora.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.king_grey.yozora.data.models.AppNotification
import com.king_grey.yozora.data.models.NotificationKind
import com.king_grey.yozora.data.repositories.NotificationRepository
import com.king_grey.yozora.notifications.Notifier
import java.time.Instant
import kotlinx.coroutines.launch
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class NotificationsViewModel @Inject constructor(
    repository: NotificationRepository,
    private val notifier: Notifier,
) : ViewModel() {
    /** Shows one the way a real one looks, to see that they get through. Nothing is added to the list. */
    fun sendTest(title: String) {
        val latest = feed.value?.firstOrNull()
        viewModelScope.launch {
            notifier.post(latest ?: AppNotification(0, NotificationKind.Episode, 154587, title, "", 1, Instant.now()))
        }
    }

    /** Null while the saved list is being read, so the empty message does not flash. */
    val feed: StateFlow<List<AppNotification>?> =
        repository.feed.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}
