package com.king_grey.yozora.ui.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.king_grey.yozora.data.models.Account
import com.king_grey.yozora.data.remote.anilist.AniListAuth
import com.king_grey.yozora.data.repositories.AccountRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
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

    fun signOut() {
        viewModelScope.launch { repository.signOut() }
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
