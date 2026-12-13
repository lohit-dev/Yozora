package com.king_grey.yozora.utils

import java.io.IOException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart

/**
 * One load of a screen's data, as the screen needs to see it.
 *
 * - [value] null and not [failed]: the first load is still running (draw a skeleton).
 * - [value] set: draw it. [refreshing] is true while a pull to refresh is waiting for its answer.
 * - [failed]: AniList could not be reached and there is nothing to show. A failed refresh never gets here:
 *   it keeps the old [value] on screen and only ends the spinner.
 */
data class Fetch<out T>(
    val value: T? = null,
    val refreshing: Boolean = false,
    val failed: Boolean = false,
)

/** The pulls of one screen. A request made while the previous one is running replaces it. */
class RefreshRequests {
    private val events = MutableSharedFlow<Unit>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    fun request() {
        events.tryEmit(Unit)
    }

    /**
     * Runs [source] once, then again with `refresh = true` for every [request]. The returned flow never completes
     * (the sources follow the account or the week), so "refreshing" ends on the first answer of a run, not on its end.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun <T> fetch(source: (refresh: Boolean) -> Flow<T>): Flow<Fetch<T>> = flow {
        var latest: T? = null
        emitAll(
            events
                .map { true }
                .onStart { emit(false) }
                .flatMapLatest { refresh ->
                    source(refresh)
                        .map { Fetch(it) }
                        .onEach { latest = it.value }
                        .catch { error ->
                            if (error !is IOException) throw error
                            emit(Fetch(value = latest, failed = latest == null))
                        }
                        .onStart { if (refresh) emit(Fetch(value = latest, refreshing = true)) }
                },
        )
    }
}
