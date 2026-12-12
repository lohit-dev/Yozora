package com.king_grey.yozora.data.remote.anilist

import com.king_grey.yozora.data.models.AiringState
import com.king_grey.yozora.data.models.WatchStatus
import com.king_grey.yozora.data.remote.anilist.dto.LibraryResponse
import com.king_grey.yozora.data.remote.anilist.mapping.toContinueEntry
import com.king_grey.yozora.data.remote.anilist.mapping.toEntries
import com.king_grey.yozora.data.remote.anilist.mapping.toFeatured
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LibraryMappingTest {

    private val json = Json { ignoreUnknownKeys = true; explicitNulls = false }

    private val reply = """
        {"MediaListCollection":{"hasNextChunk":false,"lists":[
          {"isCustomList":false,"entries":[
            {"status":"CURRENT","progress":12,"score":9.5,"updatedAt":1797000000,
             "media":{"id":16498,"status":"FINISHED","episodes":25,"duration":24,"genres":["Action","Drama"],
                      "title":{"romaji":"Shingeki no Kyojin","english":"Attack on Titan"},
                      "coverImage":{"large":"https://img/l.jpg","extraLarge":"https://img/xl.jpg"}}},
            {"status":"REPEATING","progress":3,"score":0,"updatedAt":1796000000,
             "media":{"id":21,"status":"RELEASING","episodes":null,"duration":null,"title":{"romaji":"One Piece"},"coverImage":null}}
          ]},
          {"isCustomList":false,"entries":[
            {"status":"DROPPED","progress":2,"score":0,"updatedAt":1795000000,"media":{"id":30,"status":"NOT_YET_RELEASED","title":{"romaji":"Soon"}}}
          ]},
          {"isCustomList":true,"entries":[
            {"status":"CURRENT","progress":12,"score":9.5,"updatedAt":1797000000,"media":{"id":16498,"title":{"romaji":"Duplicate"}}}
          ]}
        ]}}
    """.trimIndent()

    private val entries = json.decodeFromString<LibraryResponse>(reply).collection.toEntries()

    @Test
    fun skipsCustomListsSoNothingIsCountedTwice() {
        assertEquals(listOf(16498L, 21L, 30L), entries.map { it.id })
    }

    @Test
    fun mapsStatusesAndAiringState() {
        assertEquals(listOf(WatchStatus.Watching, WatchStatus.Watching, WatchStatus.Dropped), entries.map { it.status })
        assertEquals(listOf(AiringState.Finished, AiringState.Airing, AiringState.Upcoming), entries.map { it.airing })
    }

    @Test
    fun zeroScoreMeansUnscoredAndMissingEpisodesStayUnknown() {
        assertEquals(9.5, entries[0].score!!, 0.0)
        assertNull(entries[1].score)
        assertNull(entries[1].episodes)
        assertEquals("Attack on Titan", entries[0].title)
        assertEquals("One Piece", entries[1].title)
    }

    @Test
    fun continueEntryPointsAtTheNextEpisodeAndSeriesProgress() {
        val aot = entries[0].toContinueEntry()
        assertEquals(13, aot.episode)
        assertEquals(12f / 25f, aot.progress, 0.0001f)
        assertEquals(0f, entries[1].toContinueEntry().progress, 0f)
        assertEquals("https://img/xl.jpg", entries[0].toFeatured().cover)
        assertEquals(13, entries[0].toFeatured().nextEpisode)
    }
}
