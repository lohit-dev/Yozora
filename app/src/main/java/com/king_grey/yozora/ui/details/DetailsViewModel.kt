package com.king_grey.yozora.ui.details

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.king_grey.yozora.data.models.TitleDetails
import com.king_grey.yozora.data.repositories.DetailsRepository
import com.king_grey.yozora.navigation.Routes
import com.king_grey.yozora.utils.Fetch
import com.king_grey.yozora.utils.RefreshRequests
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn

/** One show's page: loading (`value` null), failed, or ready. The id comes from the route. */
@HiltViewModel
class DetailsViewModel @Inject constructor(
    savedState: SavedStateHandle,
    details: DetailsRepository,
) : ViewModel() {

    private val id: Long = savedState.get<Long>(Routes.TitleArg) ?: 0L
    private val pulls = RefreshRequests()

    val state: StateFlow<Fetch<TitleDetails>> = pulls
        .fetch { refresh -> flow { emit(details.details(id, refresh)) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Fetch())

    /** Asks AniList again, for the retry button. */
    fun retry() {
        pulls.request()
    }
}
