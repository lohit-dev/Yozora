package com.king_grey.yozora.data.remote.anilist

import com.king_grey.yozora.data.remote.anilist.dto.ContinueArtMedia
import com.king_grey.yozora.data.remote.anilist.dto.StreamingEpisodeDto
import com.king_grey.yozora.data.remote.anilist.mapping.stillFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ContinueArtTest {

    private val episodes = listOf(
        StreamingEpisodeDto(title = "Episode 7 - Something", thumbnail = "https://img/e7.jpg"),
        StreamingEpisodeDto(title = "Episode 8 - Next", thumbnail = "https://img/e8.jpg"),
        StreamingEpisodeDto(title = "Episode 9 - No picture", thumbnail = null),
    )

    @Test
    fun theNextEpisodesOwnPictureWins() {
        assertEquals("https://img/e8.jpg", ContinueArtMedia(1, "https://img/banner.jpg", episodes).stillFor(8))
    }

    @Test
    fun withoutThatEpisodeTheBannerStandsIn() {
        assertEquals("https://img/banner.jpg", ContinueArtMedia(1, "https://img/banner.jpg", episodes).stillFor(9))
        assertEquals("https://img/banner.jpg", ContinueArtMedia(1, "https://img/banner.jpg", episodes).stillFor(30))
    }

    @Test
    fun withNeitherThePosterIsLeftToTheScreen() {
        assertNull(ContinueArtMedia(1, null, emptyList()).stillFor(2))
    }
}
