package com.king_grey.yozora.utils

import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlin.time.Duration.Companion.milliseconds
import org.junit.Assert.assertEquals
import org.junit.Test

class FetchTest {

    /** Collects [pulls] into a channel so each test can read the states one by one. */
    private fun CoroutineScope.collect(pulls: RefreshRequests, source: (Boolean) -> kotlinx.coroutines.flow.Flow<Int>): Pair<Channel<Fetch<Int>>, kotlinx.coroutines.Job> {
        val seen = Channel<Fetch<Int>>(Channel.UNLIMITED)
        val job = launch(Dispatchers.Default) { pulls.fetch(source).collect { seen.send(it) } }
        return seen to job
    }

    @Test
    fun refreshEndsOnTheFirstAnswerEvenWhenTheSourceNeverCompletes() = runBlocking {
        withTimeout(5_000.milliseconds) {
            val pulls = RefreshRequests()
            val (seen, job) = collect(pulls) { refresh -> flow { emit(if (refresh) 2 else 1); awaitCancellation() } }
            assertEquals(Fetch(1), seen.receive())
            delay(100.milliseconds)
            pulls.request()
            assertEquals(Fetch(1, refreshing = true), seen.receive())
            assertEquals(Fetch(2), seen.receive())
            job.cancel()
        }
    }

    @Test
    fun aFailedRefreshKeepsTheValueAndStopsTheSpinner() = runBlocking {
        withTimeout(5_000.milliseconds) {
            val pulls = RefreshRequests()
            val (seen, job) = collect(pulls) { refresh -> flow { if (refresh) throw IOException() else { emit(1); awaitCancellation() } } }
            assertEquals(Fetch(1), seen.receive())
            delay(100.milliseconds)
            pulls.request()
            assertEquals(Fetch(1, refreshing = true), seen.receive())
            assertEquals(Fetch(1), seen.receive())
            job.cancel()
        }
    }

    @Test
    fun aFailedFirstLoadWithNothingToShowIsAFailure() = runBlocking {
        withTimeout(5_000.milliseconds) {
            val (seen, job) = collect(RefreshRequests()) { flow { throw IOException() } }
            assertEquals(Fetch<Int>(failed = true), seen.receive())
            job.cancel()
        }
    }
}
