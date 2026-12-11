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
            entry("Black Clover", R.drawable.onboarding_poster_1, Watching, Airing, 7, 170, 8.6, 2),
            entry("Demon Slayer", R.drawable.onboarding_poster_8, Watching, Finished, 19, 26, 8.5, 5),
            entry("Jujutsu Kaisen", R.drawable.onboarding_poster_4, Watching, Airing, 7, 24, 8.7, 9),
            entry("My Hero Academia", R.drawable.onboarding_poster_3, Watching, Finished, 12, 13, 7.9, 26),
            entry("Mashle", R.drawable.onboarding_poster_2, Watching, Airing, 3, 12, 7.8, 30),
            entry("One Piece", R.drawable.onboarding_poster_7, Watching, Airing, 1090, null, 8.9, 50),

            entry("Weathering With You", R.drawable.onboarding_poster_9, Planning, Finished, 0, 1, 8.0, 70),
            entry("Death Note", R.drawable.onboarding_poster_5, Planning, Finished, 0, 37, 8.6, 96),
            entry("Dragon Ball Super", R.drawable.onboarding_poster_6, Planning, Finished, 0, 131, 8.3, 120),
            entry("Demon Slayer: Mugen Train", R.drawable.onboarding_poster_8, Planning, Finished, 0, 1, 8.2, 140),
            entry("Jujutsu Kaisen 0", R.drawable.onboarding_poster_4, Planning, Finished, 0, 1, 8.4, 160),

            entry("Death Note: Relight", R.drawable.onboarding_poster_5, Completed, Finished, 2, 2, 7.6, 200),
            entry("Dragon Ball Super: Broly", R.drawable.onboarding_poster_6, Completed, Finished, 1, 1, 8.1, 240),
            entry("One Piece Film: Red", R.drawable.onboarding_poster_7, Completed, Finished, 1, 1, 7.9, 300),
            entry("My Hero Academia: Heroes Rising", R.drawable.onboarding_poster_3, Completed, Finished, 1, 1, 7.7, 360),
            entry("Black Clover: Sword of the Wizard King", R.drawable.onboarding_poster_1, Completed, Finished, 1, 1, 7.5, 400),
            entry("Your Name", R.drawable.onboarding_poster_9, Completed, Finished, 1, 1, 8.8, 480),

            // Paused is empty on purpose: it shows the empty state.
        )
    }
}
