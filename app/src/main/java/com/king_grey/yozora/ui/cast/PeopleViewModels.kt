package com.king_grey.yozora.ui.cast

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.king_grey.yozora.data.models.ActorDetails
import com.king_grey.yozora.data.models.CharacterDetails
import com.king_grey.yozora.data.models.VoiceRole
import com.king_grey.yozora.data.repositories.DetailsRepository
import com.king_grey.yozora.navigation.Routes
import com.king_grey.yozora.utils.Fetch
import com.king_grey.yozora.utils.RefreshRequests
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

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

/** The roles after the first page, as the user asked for them. */
data class MoreRoles(
    val roles: List<VoiceRole> = emptyList(),
    val nextPage: Int = 2,
    /** Null until a second page has answered: the first page's own word stands until then. */
    val hasNext: Boolean? = null,
    val loading: Boolean = false,
    val failed: Boolean = false,
)

/** One voice actor's page. The id comes from the route; roles beyond the first page come one page per "Show more". */
@HiltViewModel
class ActorViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val repository: DetailsRepository,
) : ViewModel() {
    private val id: Long = savedState.get<Long>(Routes.TitleArg) ?: 0L
    private val pulls = RefreshRequests()
    private val _more = MutableStateFlow(MoreRoles())
    val more: StateFlow<MoreRoles> = _more.asStateFlow()
    private var job: Job? = null

    val state: StateFlow<Fetch<ActorDetails>> = pulls.fetch { _ -> flow { emit(repository.actor(id)) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Fetch())

    fun retry() {
        job?.cancel()
        _more.value = MoreRoles()
        pulls.request()
    }

    /** Fetches the next 25 roles; a no-op while one page is already on its way or there is none left. */
    fun showMore() {
        val now = _more.value
        val hasNext = now.hasNext ?: state.value.value?.hasNext ?: false
        if (job?.isActive == true || !hasNext) return
        job = viewModelScope.launch {
            _more.update { it.copy(loading = true, failed = false) }
            try {
                val page = repository.actor(id, now.nextPage)
                _more.update { current ->
                    // The same part can come on two pages when the order shifts between requests.
                    val seen = current.roles.mapTo(HashSet()) { it.key }
                    current.copy(
                        roles = current.roles + page.roles.filter { it.key !in seen },
                        nextPage = current.nextPage + 1,
                        hasNext = page.hasNext,
                        loading = false,
                    )
                }
            } catch (_: IOException) {
                _more.update { it.copy(loading = false, failed = true) }
            }
        }
    }
}
