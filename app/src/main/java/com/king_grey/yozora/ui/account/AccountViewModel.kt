package com.king_grey.yozora.ui.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.king_grey.yozora.data.models.Account
import com.king_grey.yozora.data.models.AccountStats
import com.king_grey.yozora.data.remote.anilist.AniListAuth
import com.king_grey.yozora.data.repositories.AccountRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** The signed-in user, and the hand-off of AniList's redirect to the repository. */
@HiltViewModel
class AccountViewModel @Inject constructor(
    private val repository: AccountRepository,
) : ViewModel() {

    val account: StateFlow<Account?> = repository.account.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val failures = Channel<Unit>(Channel.BUFFERED)

    /** Emits once each time a sign-in did not complete, so the screen can say so. */
    val signInFailed: Flow<Unit> = failures.receiveAsFlow()

    private val _stats = MutableStateFlow<AccountStats?>(null)
    val stats: StateFlow<AccountStats?> = _stats.asStateFlow()

    private val _syncing = MutableStateFlow(false)
    val syncing: StateFlow<Boolean> = _syncing.asStateFlow()

    /** Reads the totals again. On failure the old ones stay, and the screen's "synced" time shows their age. */
    fun sync() {
        if (_syncing.value) return
        _syncing.value = true
        viewModelScope.launch {
            try {
                _stats.value = repository.stats()
            } catch (_: IOException) {
                // Keep what is on screen.
            } finally {
                _syncing.value = false
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            repository.signOut()
            _stats.value = null
        }
    }

    /** [fragment] is everything after the # in yozora://auth#access_token=... */
    fun onRedirect(fragment: String?) {
        val token = AniListAuth.tokenFrom(fragment)
        viewModelScope.launch {
            if (token == null) return@launch failures.send(Unit)
            try {
                repository.signIn(token)
            } catch (_: IOException) {
                failures.send(Unit)
            }
        }
    }
}
