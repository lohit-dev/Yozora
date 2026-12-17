package com.king_grey.yozora.data.remote.anilist

import com.king_grey.yozora.data.models.TitleStatus
import com.king_grey.yozora.data.remote.anilist.dto.DetailsResponse
import com.king_grey.yozora.data.remote.anilist.mapping.toDetails
import com.king_grey.yozora.data.remote.anilist.mapping.toPlainText
import com.king_grey.yozora.data.remote.anilist.mapping.toSentence
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class DetailsMappingTest {

    private val json = Json { ignoreUnknownKeys = true; explicitNulls = false }

    private val reply = """
        {"Media":{"id":113415,"format":"TV","status":"RELEASING","episodes":24,"duration":24,"source":"MANGA","seasonYear":2020,
          "averageScore":87,"genres":["Action","Supernatural"],"siteUrl":"https://anilist.co/anime/113415",
          "description":"A boy swallows a relic.<br><br>He joins <i>Jujutsu</i> High &amp; fights.",
          "title":{"romaji":"Jujutsu Kaisen","english":"Jujutsu Kaisen"},
          "coverImage":{"large":"https://img/l.jpg","extraLarge":"https://img/x.jpg"},
          "nextAiringEpisode":{"episode":8,"airingAt":1735684200},
          "studios":{"nodes":[{"name":"MAPPA"}]},
          "trailer":{"id":"abc123","site":"youtube"},
          "relations":{"edges":[
            {"relationType":"SEQUEL","node":{"id":145064,"type":"ANIME","format":"TV","title":{"romaji":"Jujutsu Kaisen 2"},"coverImage":{"large":"https://img/s.jpg"}}},
            {"relationType":"ADAPTATION","node":{"id":101517,"type":"MANGA","format":"MANGA","title":{"romaji":"Jujutsu Kaisen"}}},
            {"relationType":"PREQUEL","node":{"id":1,"type":"ANIME","format":"MOVIE","title":{"romaji":"Jujutsu Kaisen 0"}}}]},
          "externalLinks":[
            {"url":"https://crunchyroll.com/jjk","site":"Crunchyroll","type":"STREAMING","isDisabled":false},
            {"url":"https://crunchyroll.com/jjk-2","site":"Crunchyroll","type":"STREAMING"},
            {"url":"https://netflix.com/jjk","site":"Netflix","type":"STREAMING","isDisabled":true},
            {"url":"https://jjk.fandom.com","site":"Fandom","type":"INFO"}],
          "streamingEpisodes":[
            {"title":"Episode 12 - Late","url":"https://crunchyroll.com/e12"},
            {"title":"Episode 1 - Ryomen Sukuna","thumbnail":"https://img/e1.jpg","url":"https://crunchyroll.com/e1","site":"Crunchyroll"},
            {"title":null,"url":"https://crunchyroll.com/e2"},
            {"title":"No link"}],
          "characters":{"edges":[
            {"role":"MAIN","node":{"name":{"userPreferred":"Yuji Itadori"},"image":{"large":"https://img/yuji.jpg"}},"voiceActors":[{"name":{"userPreferred":"Junya Enoki"}}]},
            {"role":"SUPPORTING","node":{"name":{"userPreferred":"Satoru Gojo"}},"voiceActors":[]},
            {"role":"SUPPORTING","node":null,"voiceActors":[]}]},
          "recommendations":{"nodes":[
            {"rating":10,"mediaRecommendation":{"id":2,"format":"TV","averageScore":85,"genres":["Action"],"title":{"romaji":"Demon Slayer"},"coverImage":{"large":"https://img/2.jpg"}}},
            {"rating":0,"mediaRecommendation":{"id":3,"title":{"romaji":"Disliked"}}}]}}}
    """.trimIndent()

    @Test
    fun mapsEveryPartOfTheReply() {
        val details = json.decodeFromString(DetailsResponse.serializer(), reply).media.toDetails()!!

        assertEquals("Jujutsu Kaisen", details.title)
        assertEquals("https://img/x.jpg", details.cover)
        assertEquals(TitleStatus.Releasing, details.status)
        assertEquals(8.7, details.score!!, 0.0001)
        assertEquals("MAPPA", details.studio)
        assertEquals("Manga", details.source)
        assertEquals(8, details.next!!.number)
        assertEquals("https://www.youtube.com/watch?v=abc123", details.trailer!!.url)
        assertEquals("https://anilist.co/anime/113415", details.shareUrl)
    }

    @Test
    fun watchKeepsOneLiveStreamingLinkPerSite() {
        val watch = json.decodeFromString(DetailsResponse.serializer(), reply).media.toDetails()!!.watch

        assertEquals(listOf("Crunchyroll"), watch.map { it.site })
        assertEquals("https://crunchyroll.com/jjk", watch[0].url)
    }

    @Test
    fun episodeListKeepsEpisodesThatCanBeTitledAndOpenedInOrder() {
        val episodes = json.decodeFromString(DetailsResponse.serializer(), reply).media.toDetails()!!.episodeList

        assertEquals(listOf("Episode 1 - Ryomen Sukuna", "Episode 12 - Late"), episodes.map { it.title })
        assertEquals("https://img/e1.jpg", episodes[0].thumbnail)
    }

    @Test
    fun relatedKeepsAnimeInStoryOrderWithHowTheyRelate() {
        val related = json.decodeFromString(DetailsResponse.serializer(), reply).media.toDetails()!!.related

        assertEquals(listOf("Jujutsu Kaisen 0", "Jujutsu Kaisen 2"), related.map { it.title })
        assertEquals("Prequel · Movie", related[0].meta)
        assertEquals("Sequel · TV", related[1].meta)
    }

    @Test
    fun trailerPictureFallsBackToYouTubesOwn() {
        val trailer = json.decodeFromString(DetailsResponse.serializer(), reply).media.toDetails()!!.trailer!!

        assertEquals("https://img.youtube.com/vi/abc123/hqdefault.jpg", trailer.thumbnail)
    }

    @Test
    fun castKeepsNamedCharactersAndTheirVoices() {
        val cast = json.decodeFromString(DetailsResponse.serializer(), reply).media.toDetails()!!.cast

        assertEquals(listOf("Yuji Itadori", "Satoru Gojo"), cast.map { it.name })
        assertEquals("Junya Enoki", cast[0].voice)
        assertEquals("Main", cast[0].role)
        assertNull(cast[1].voice)
        assertNull(cast[1].image)
    }

    @Test
    fun similarDropsWhatNobodyRatedUp() {
        val similar = json.decodeFromString(DetailsResponse.serializer(), reply).media.toDetails()!!.similar

        assertEquals(listOf(2L), similar.map { it.id })
    }

    @Test
    fun aShowWithoutATitleHasNoPage() {
        val media = json.decodeFromString(DetailsResponse.serializer(), """{"Media":{"id":1}}""").media
        assertNull(media.toDetails())
    }

    @Test
    fun aBareShowStillMapsWithEmptyParts() {
        val media = json.decodeFromString(DetailsResponse.serializer(), """{"Media":{"id":1,"title":{"romaji":"X"}}}""").media
        val details = media.toDetails()
        assertNotNull(details)
        assertEquals("", details!!.synopsis)
        assertNull(details.trailer)
        assertNull(details.next)
        assertEquals(emptyList<Any>(), details.cast)
        assertEquals(emptyList<Any>(), details.watch)
        assertEquals(emptyList<Any>(), details.related)
        assertEquals(emptyList<Any>(), details.episodeList)
    }

    @Test
    fun synopsisKeepsParagraphsAndDropsMarkup() {
        val text = "A boy swallows a relic.<br><br>He joins <i>Jujutsu</i> High &amp; fights.".toPlainText()
        assertEquals("A boy swallows a relic.\n\nHe joins Jujutsu High & fights.", text)
        assertEquals("", null.toPlainText())
    }

    @Test
    fun sentencesAreMadeFromAniListConstants() {
        assertEquals("Light novel", "LIGHT_NOVEL".toSentence())
    }
}
