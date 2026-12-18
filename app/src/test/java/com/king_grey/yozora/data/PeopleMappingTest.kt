package com.king_grey.yozora.data

import com.king_grey.yozora.data.remote.anilist.dto.CastResponse
import com.king_grey.yozora.data.remote.anilist.mapping.toCastPage
import com.king_grey.yozora.data.remote.anilist.mapping.toCharacterText
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PeopleMappingTest {
    private val json = Json { ignoreUnknownKeys = true; explicitNulls = false }

    @Test
    fun castPageKeepsBothLanguagesAndTheTotal() {
        val reply = json.decodeFromString(
            CastResponse.serializer(),
            """{"Media":{"title":{"romaji":"Jujutsu Kaisen","english":"Jujutsu Kaisen"},"characters":{"pageInfo":{"hasNextPage":true,"total":40},"edges":[
              {"role":"MAIN","node":{"id":1,"name":{"userPreferred":"Yuji Itadori"},"image":{"large":"c.png"}},
               "jp":[{"id":10,"name":{"userPreferred":"Junya Enoki"},"image":{"large":"j.png"}}],
               "en":[{"id":11,"name":{"userPreferred":"Adam McArthur"}}]},
              {"role":"SUPPORTING","node":{"id":2,"name":{"userPreferred":"Satoru Gojo"}},"jp":[],"en":[]}]}}}""",
        )
        val page = reply.toCastPage()
        assertEquals("Jujutsu Kaisen", page.title)
        assertEquals(40, page.total)
        assertEquals(true, page.hasNext)
        assertEquals(2, page.items.size)
        assertEquals("Junya Enoki", page.items[0].japanese?.name)
        assertEquals(11L, page.items[0].english?.id)
        assertNull(page.items[1].japanese)
    }

    @Test
    fun characterTextDropsSpoilersAndMarkup() {
        assertEquals("A boy. Brave.", "__A boy.__ ~!He dies.!~ Brave.".toCharacterText().replace("  ", " "))
    }
}
