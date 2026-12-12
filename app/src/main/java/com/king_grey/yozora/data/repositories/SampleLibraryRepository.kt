package com.king_grey.yozora.data.repositories

import com.king_grey.yozora.R
import com.king_grey.yozora.data.models.AiringState
import com.king_grey.yozora.data.models.AiringState.Airing
import com.king_grey.yozora.data.models.AiringState.Finished
import com.king_grey.yozora.data.models.LibraryEntry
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
        ) = LibraryEntry(nextId++, title, cover, status, airing, progress, episodes, score, Now.minus(hoursAgo, ChronoUnit.HOURS))

        val Entries = listOf(
            entry("Attack on Titan", R.drawable.onboarding_poster_1, Watching, Airing, 12, 25, 9.0, 1),
            entry("Demon Slayer", R.drawable.onboarding_poster_2, Watching, Finished, 19, 26, 8.5, 2),
            entry("Jujutsu Kaisen", R.drawable.onboarding_poster_3, Watching, Airing, 7, 24, 8.7, 5),
            entry("Chainsaw Man", R.drawable.onboarding_poster_19, Watching, Finished, 8, 12, 8.3, 9),
            entry("One-Punch Man", R.drawable.onboarding_poster_7, Watching, Airing, 10, 12, 8.6, 15),
            entry("Fullmetal Alchemist: Brotherhood", R.drawable.onboarding_poster_11, Watching, Finished, 35, 64, 9.2, 20),

            entry("Death Note", R.drawable.onboarding_poster_4, Planning, Finished, 0, 37, 8.6, 30),
            entry("My Hero Academia", R.drawable.onboarding_poster_5, Planning, Finished, 0, 13, 7.9, 45),
            entry("Hunter x Hunter", R.drawable.onboarding_poster_6, Planning, Finished, 0, 148, 9.0, 60),

            entry("Tokyo Ghoul", R.drawable.onboarding_poster_9, Paused, Finished, 5, 12, 7.8, 130),
            entry("The Promised Neverland", R.drawable.onboarding_poster_20, Paused, Finished, 4, 12, 8.0, 150),

            entry("Your Name.", R.drawable.onboarding_poster_15, Completed, Finished, 1, 1, 8.8, 200),
            entry("Attack on Titan Season 2", R.drawable.onboarding_poster_10, Completed, Finished, 12, 12, 9.1, 240),
            entry("Your lie in April", R.drawable.onboarding_poster_24, Completed, Finished, 22, 22, 8.6, 500),
        )
    }
}
