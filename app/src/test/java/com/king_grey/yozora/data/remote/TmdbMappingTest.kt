package com.king_grey.yozora.data.remote

import com.king_grey.yozora.data.remote.tmdb.TmdbIds
import com.king_grey.yozora.data.remote.tmdb.TmdbImages
import com.king_grey.yozora.data.remote.tmdb.bestLogo
import com.king_grey.yozora.data.remote.tmdb.mediaType
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TmdbMappingTest {

    private val json = Json { ignoreUnknownKeys = true; explicitNulls = false }

    private fun images(logos: String) = json.decodeFromString(TmdbImages.serializer(), """{"id":1,"logos":[$logos]}""")

    @Test
    fun englishBeatsABetterVotedLogoInAnotherLanguage() {
        val found = images(
            """{"file_path":"/ja.png","iso_639_1":"ja","vote_average":9.0},
               {"file_path":"/low.png","iso_639_1":"en","vote_average":1.0},
               {"file_path":"/high.png","iso_639_1":"en","vote_average":5.0}""",
        )
        assertEquals("https://image.tmdb.org/t/p/w500/high.png", found.bestLogo())
    }

    @Test
    fun svgLogosAreSkipped() {
        val found = images("""{"file_path":"/a.svg","iso_639_1":"en"},{"file_path":"/b.png","iso_639_1":null}""")
        assertEquals("https://image.tmdb.org/t/p/w500/b.png", found.bestLogo())
        assertNull(images("").bestLogo())
    }

    @Test
    fun aSeasonMeansTvWhateverTheFormat() {
        assertEquals("tv", TmdbIds(themoviedb = 1, season = 0).mediaType("MOVIE"))
        assertEquals("tv", TmdbIds(themoviedb = 1).mediaType("TV"))
        assertEquals("movie", TmdbIds(themoviedb = 1).mediaType("OVA"))
        assertEquals("movie", TmdbIds(themoviedb = 1).mediaType("MOVIE"))
    }
}
