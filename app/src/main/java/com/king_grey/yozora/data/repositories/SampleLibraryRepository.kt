package com.king_grey.yozora.data.repositories

import com.king_grey.yozora.R
import com.king_grey.yozora.data.models.AiringState
import com.king_grey.yozora.data.models.AiringState.Airing
import com.king_grey.yozora.data.models.AiringState.Finished
import com.king_grey.yozora.data.models.Genre
import com.king_grey.yozora.data.models.Genre.Action
import com.king_grey.yozora.data.models.Genre.Adventure
import com.king_grey.yozora.data.models.Genre.Comedy
import com.king_grey.yozora.data.models.Genre.Drama
import com.king_grey.yozora.data.models.Genre.Fantasy
import com.king_grey.yozora.data.models.Genre.Romance
import com.king_grey.yozora.data.models.LibraryEntry
import com.king_grey.yozora.data.models.MediaFormat
import com.king_grey.yozora.data.models.Season
import com.king_grey.yozora.data.models.Season.Autumn
import com.king_grey.yozora.data.models.Season.Spring
import com.king_grey.yozora.data.models.Season.Summer
import com.king_grey.yozora.data.models.Season.Winter
import com.king_grey.yozora.data.models.WatchStatus
import com.king_grey.yozora.data.models.WatchStatus.Completed
import com.king_grey.yozora.data.models.WatchStatus.Paused
import com.king_grey.yozora.data.models.WatchStatus.Planning
import com.king_grey.yozora.data.models.WatchStatus.Watching
import java.time.Instant
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/**
 * Made-up list for checking the Library UI, reusing the onboarding posters.
 * Delete this and bind the AniList repository instead when the data layer lands.
 */
@Singleton
class SampleLibraryRepository @Inject constructor() : LibraryRepository {

    override fun entries(): Flow<List<LibraryEntry>> = flowOf(Entries)

    private companion object {
        private val Now: Instant = Instant.now()

        private var nextId = 1L

        /** [hoursAgo] makes "recently updated" order visible. */
        private fun entry(
            title: String,
            cover: Int,
            status: WatchStatus,
            airing: AiringState,
            progress: Int,
            episodes: Int?,
            score: Double?,
            hoursAgo: Long,
            genres: Set<Genre>,
            season: Season,
            year: Int,
            format: MediaFormat = MediaFormat.Tv,
        ) = LibraryEntry(
            id = nextId++,
            title = title,
            cover = cover,
            status = status,
            airing = airing,
            progress = progress,
            episodes = episodes,
            score = score,
            updatedAt = Now.minus(hoursAgo, ChronoUnit.HOURS),
            genres = genres,
            season = season,
            format = format,
            year = year,
        )

        val Entries = listOf(
            entry("Attack on Titan", R.drawable.onboarding_poster_1, Watching, Airing, 12, 25, 9.0, 1, setOf(Action, Drama, Fantasy), Spring, 2013),
            entry("Demon Slayer", R.drawable.onboarding_poster_2, Watching, Finished, 19, 26, 8.5, 2, setOf(Action, Fantasy), Spring, 2019),
            entry("Jujutsu Kaisen", R.drawable.onboarding_poster_3, Watching, Airing, 7, 24, 8.7, 5, setOf(Action, Fantasy), Autumn, 2020),
            entry("Chainsaw Man", R.drawable.onboarding_poster_19, Watching, Finished, 8, 12, 8.3, 9, setOf(Action, Fantasy), Autumn, 2022),
            entry("One-Punch Man", R.drawable.onboarding_poster_7, Watching, Airing, 10, 12, 8.6, 15, setOf(Action, Comedy), Autumn, 2015),
            entry("Fullmetal Alchemist: Brotherhood", R.drawable.onboarding_poster_11, Watching, Finished, 35, 64, 9.2, 20, setOf(Action, Adventure, Drama, Fantasy), Spring, 2009),

            entry("Death Note", R.drawable.onboarding_poster_4, Planning, Finished, 0, 37, 8.6, 30, setOf(Drama), Autumn, 2006),
            entry("My Hero Academia", R.drawable.onboarding_poster_5, Planning, Finished, 0, 13, 7.9, 45, setOf(Action, Adventure), Spring, 2016),
            entry("Hunter x Hunter", R.drawable.onboarding_poster_6, Planning, Finished, 0, 148, 9.0, 60, setOf(Action, Adventure, Fantasy), Autumn, 2011),

            entry("Tokyo Ghoul", R.drawable.onboarding_poster_9, Paused, Finished, 5, 12, 7.8, 130, setOf(Action, Drama, Fantasy), Summer, 2014),
            entry("The Promised Neverland", R.drawable.onboarding_poster_20, Paused, Finished, 4, 12, 8.0, 150, setOf(Drama, Fantasy), Winter, 2019),

            entry("Your Name.", R.drawable.onboarding_poster_15, Completed, Finished, 1, 1, 8.8, 200, setOf(Drama, Fantasy, Romance), Summer, 2016, MediaFormat.Movie),
            entry("Attack on Titan Season 2", R.drawable.onboarding_poster_10, Completed, Finished, 12, 12, 9.1, 240, setOf(Action, Drama, Fantasy), Spring, 2017),
            entry("Your lie in April", R.drawable.onboarding_poster_24, Completed, Finished, 22, 22, 8.6, 500, setOf(Drama, Romance), Autumn, 2014),
        )
    }
}
