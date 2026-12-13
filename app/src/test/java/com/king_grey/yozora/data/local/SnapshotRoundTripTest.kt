package com.king_grey.yozora.data.local

import com.king_grey.yozora.data.models.AiringEpisode
import com.king_grey.yozora.data.models.AiringState
import com.king_grey.yozora.data.models.ContinueEntry
import com.king_grey.yozora.data.models.Featured
import com.king_grey.yozora.data.models.GenreTile
import com.king_grey.yozora.data.models.HomeFeed
import com.king_grey.yozora.data.models.HomeTitle
import com.king_grey.yozora.data.models.LibraryEntry
import com.king_grey.yozora.data.models.RankedTitle
import com.king_grey.yozora.data.models.Season
import com.king_grey.yozora.data.models.SeasonSpotlight
import com.king_grey.yozora.data.models.WatchStatus
import java.time.Instant
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.serializer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** What the snapshot cache writes must read back identical, or a cold start would show different data than the last run. */
class SnapshotRoundTripTest {
    private val json = Json { ignoreUnknownKeys = true }
    private val at = Instant.ofEpochMilli(1_765_000_000_123)

    private inline fun <reified T> roundTrip(value: T): T {
        val serializer = serializer<T>()
        return json.decodeFromString(serializer, json.encodeToString(serializer, value))
    }

    @Test
    fun airingEpisodeKeepsItsInstantToTheMillisecond() {
        val episode = AiringEpisode(id = 1, titleId = 2, title = "Show", cover = "u", episode = 5, airsAt = at, reminder = true)
        assertEquals(episode, roundTrip(episode))
    }

    @Test
    fun instantIsStoredAsEpochMillis() {
        val episode = AiringEpisode(id = 1, titleId = 2, title = "Show", cover = "u", episode = 5, airsAt = at, reminder = false)
        assertTrue(json.encodeToString(AiringEpisode.serializer(), episode).contains("1765000000123"))
    }

    @Test
    fun libraryEntriesKeepNullsAndEnums() {
        val entries = listOf(
            LibraryEntry(
                id = 7, title = "A", cover = "c", status = WatchStatus.Paused, airing = AiringState.Upcoming, progress = 0,
                episodes = null, score = null, updatedAt = at,
            ),
        )
        assertEquals(entries, json.decodeFromString(ListSerializer(LibraryEntry.serializer()), json.encodeToString(ListSerializer(LibraryEntry.serializer()), entries)))
    }

    @Test
    fun homeFeedSurvivesTheRoundTrip() {
        val title = HomeTitle(id = 1, title = "T", cover = "c", meta = "m")
        val feed = HomeFeed(
            hero = Featured(id = 1, title = "T", cover = "c", genres = listOf("Action"), episodeMinutes = 24, nextEpisode = null),
            continueWatching = listOf(ContinueEntry(id = 2, title = "C", cover = "c", episode = 3, episodeMinutes = null, progress = 0.5f)),
            trending = listOf(RankedTitle(title, rank = 1, change = -2)),
            recommendedFor = null,
            recommended = listOf(title),
            season = SeasonSpotlight(season = Season.entries.first(), year = 2026, seriesCount = 40, cover = "c"),
            genres = listOf(GenreTile("Drama", "c")),
            topRated = listOf(title),
        )
        assertEquals(feed, roundTrip(feed))
    }
}
