package com.king_grey.yozora.data.repositories

import com.king_grey.yozora.R
import com.king_grey.yozora.data.models.ContinueEntry
import com.king_grey.yozora.data.models.GenreTile
import com.king_grey.yozora.data.models.HomeFeed
import com.king_grey.yozora.data.models.HomeTitle
import com.king_grey.yozora.data.models.RankedTitle
import com.king_grey.yozora.data.models.SeasonSpotlight
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/**
 * Made-up Home for checking the UI, reusing the bundled posters.
 * Delete this and bind the AniList repository instead when the data layer lands.
 */
@Singleton
class SampleHomeRepository @Inject constructor() : HomeRepository {

    override fun feed(): Flow<HomeFeed> = flowOf(Feed)

    private companion object {
        fun title(id: Long, title: String, cover: Int, meta: String) = HomeTitle(id, title, cover, meta)

        val JujutsuKaisen = title(103, "Jujutsu Kaisen", R.drawable.onboarding_poster_3, "Action · 8.7")
        val OnePiece = title(108, "One Piece", R.drawable.onboarding_poster_8, "Adventure · 8.9")
        val DemonSlayer = title(102, "Demon Slayer", R.drawable.onboarding_poster_2, "Action · 8.5")
        val HunterXHunter = title(106, "Hunter x Hunter", R.drawable.onboarding_poster_6, "Action · 9.0")
        val DeathNote = title(104, "Death Note", R.drawable.onboarding_poster_4, "Thriller · 9.0")
        val YourName = title(115, "Your Name.", R.drawable.onboarding_poster_15, "Movie · 8.8")

        val Feed = HomeFeed(
            continueWatching = listOf(
                ContinueEntry(102, "Demon Slayer", R.drawable.onboarding_poster_2, season = 4, episode = 7, minutesLeft = 12, progress = 0.5f, genres = listOf("Action", "Fantasy")),
                ContinueEntry(111, "Fullmetal Alchemist", R.drawable.onboarding_poster_11, season = 1, episode = 3, minutesLeft = 14, progress = 0.45f),
                ContinueEntry(112, "Naruto", R.drawable.onboarding_poster_12, season = 1, episode = 5, minutesLeft = 9, progress = 0.62f),
                ContinueEntry(108, "One Piece", R.drawable.onboarding_poster_8, season = null, episode = 1170, minutesLeft = 6, progress = 0.28f),
                ContinueEntry(103, "Jujutsu Kaisen", R.drawable.onboarding_poster_3, season = 1, episode = 1, minutesLeft = 15, progress = 0.36f),
            ),
            trending = listOf(
                RankedTitle(JujutsuKaisen, rank = 1, change = 2),
                RankedTitle(OnePiece, rank = 2, change = 0),
                RankedTitle(DemonSlayer, rank = 3, change = -1),
                RankedTitle(HunterXHunter, rank = 4, change = 5),
            ),
            becauseYouWatched = "Jujutsu Kaisen",
            recommended = listOf(
                title(110, "Attack on Titan", R.drawable.onboarding_poster_10, "Action · 9.0"),
                title(116, "Chainsaw Man", R.drawable.onboarding_poster_19, "Action · 8.3"),
                title(105, "My Hero Academia", R.drawable.onboarding_poster_5, "Action · 8.0"),
                DeathNote,
                title(120, "The Promised Neverland", R.drawable.onboarding_poster_20, "Thriller · 8.0"),
            ),
            season = SeasonSpotlight("Fall 2026", seriesCount = 64, cover = R.drawable.onboarding_poster_21),
            genres = listOf(
                GenreTile("Adventure", R.drawable.onboarding_poster_8),
                GenreTile("Thriller", R.drawable.onboarding_poster_4),
                GenreTile("Comedy", R.drawable.onboarding_poster_23),
                GenreTile("Fantasy", R.drawable.onboarding_poster_20),
            ),
            topRated = listOf(YourName, DeathNote, OnePiece, JujutsuKaisen),
        )
    }
}
