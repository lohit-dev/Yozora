package com.king_grey.yozora.data.remote.anilist

import com.king_grey.yozora.data.models.Season
import com.king_grey.yozora.data.remote.anilist.dto.RecommendationsResponse
import com.king_grey.yozora.data.remote.anilist.mapping.toBrowse
import com.king_grey.yozora.data.remote.anilist.mapping.toHomeTitle
import com.king_grey.yozora.data.remote.anilist.mapping.toRecommended
import com.king_grey.yozora.data.remote.anilist.queries.BrowseQuery
import com.king_grey.yozora.data.remote.anilist.queries.HomeGenres
import java.time.LocalDate
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeMappingTest {

    private val json = Json { ignoreUnknownKeys = true; explicitNulls = false }

    private val genres = listOf("Adventure", "Thriller")

    private val reply = """
        {"trending":{"media":[
           {"id":1,"format":"TV","averageScore":87,"genres":["Action","Fantasy"],"duration":24,"title":{"romaji":"Jujutsu Kaisen","english":"Jujutsu Kaisen"},"coverImage":{"large":"https://img/1l.jpg","extraLarge":"https://img/1x.jpg"}},
           {"id":2,"format":"MOVIE","averageScore":88,"genres":["Drama"],"title":{"romaji":"Kimi no Na wa."},"coverImage":{"large":"https://img/2l.jpg"}},
           {"id":3,"genres":[],"title":{}}]},
         "top":{"media":[]},"popular":{"media":[]},
         "season":{"pageInfo":{"total":64},"media":[{"coverImage":{"extraLarge":"https://img/season.jpg"}}]},
         "g0":{"media":[{"coverImage":{"extraLarge":"https://img/adventure.jpg"}}]},
         "g1":{"media":[]}}
    """.trimIndent()

    @Test
    fun splitsTheAliasedReply() {
        val browse = json.decodeFromString(JsonObject.serializer(), reply).toBrowse(json, genres)

        assertEquals(3, browse.trending.size)
        assertEquals(64, browse.seasonCount)
        assertEquals("https://img/season.jpg", browse.seasonCover)
        // A genre with no show to borrow a poster from is left out, not shown blank.
        assertEquals(listOf("Adventure"), browse.genres.map { it.name })
    }

    @Test
    fun metaIsFirstGenreAndScoreOrMovie() {
        val trending = json.decodeFromString(JsonObject.serializer(), reply).toBrowse(json, genres).trending

        assertEquals("Action · 8.7", trending[0].toHomeTitle()!!.meta)
        assertEquals("Movie · 8.8", trending[1].toHomeTitle()!!.meta)
        assertEquals(null, trending[2].toHomeTitle())
    }

    @Test
    fun recommendationsDropUnratedAndOwnedTitles() {
        val reply = """
            {"Media":{"recommendations":{"nodes":[
              {"rating":10,"mediaRecommendation":{"id":5,"genres":["Action"],"averageScore":80,"title":{"romaji":"Keep"}}},
              {"rating":-2,"mediaRecommendation":{"id":6,"title":{"romaji":"Disliked"}}},
              {"rating":7,"mediaRecommendation":{"id":7,"title":{"romaji":"Owned"}}},
              {"rating":4,"mediaRecommendation":null}
            ]}}}
        """.trimIndent()
        val nodes = json.decodeFromString<RecommendationsResponse>(reply).media.recommendations.nodes

        assertEquals(listOf("Keep"), nodes.toRecommended(owned = setOf(7L)).map { it.title })
    }

    @Test
    fun seasonsAreCalendarQuarters() {
        assertEquals(Season.Winter, Season.of(LocalDate.of(2026, 1, 1)))
        assertEquals(Season.Winter, Season.of(LocalDate.of(2026, 3, 31)))
        assertEquals(Season.Spring, Season.of(LocalDate.of(2026, 4, 1)))
        assertEquals(Season.Summer, Season.of(LocalDate.of(2026, 9, 30)))
        assertEquals(Season.Fall, Season.of(LocalDate.of(2026, 12, 12)))
        assertEquals("FALL", Season.Fall.apiName)
    }

    @Test
    fun browseQueryHasOneAliasPerGenre() {
        HomeGenres.indices.forEach { assertTrue(BrowseQuery.contains("g$it: Page")) }
        assertTrue(BrowseQuery.contains("genre: \"Adventure\""))
    }
}
