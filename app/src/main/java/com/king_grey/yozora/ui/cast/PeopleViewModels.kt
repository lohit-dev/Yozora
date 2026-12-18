package com.king_grey.yozora.ui.cast

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.king_grey.yozora.data.models.ActorDetails
import com.king_grey.yozora.data.models.CharacterDetails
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

/** One character's page. The id comes from the route. */
@HiltViewModel
class CharacterViewModel @Inject constructor(
    savedState: SavedStateHandle,
    repository: DetailsRepository,
) : ViewModel() {
    private val id: Long = savedState.get<Long>(Routes.TitleArg) ?: 0L
    private val pulls = RefreshRequests()

    val state: StateFlow<Fetch<CharacterDetails>> = pulls.fetch { _ -> flow { emit(repository.character(id)) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Fetch())

    fun retry() {
        pulls.request()
    }
}

/** One voice actor's page. The id comes from the route. */
@HiltViewModel
class ActorViewModel @Inject constructor(
    savedState: SavedStateHandle,
    repository: DetailsRepository,
) : ViewModel() {
    private val id: Long = savedState.get<Long>(Routes.TitleArg) ?: 0L
    private val pulls = RefreshRequests()

    val state: StateFlow<Fetch<ActorDetails>> = pulls.fetch { _ -> flow { emit(repository.actor(id)) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Fetch())

    fun retry() {
        pulls.request()
    }
}
