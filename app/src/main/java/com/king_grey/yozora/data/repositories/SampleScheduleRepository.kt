package com.king_grey.yozora.data.repositories

import com.king_grey.yozora.R
import com.king_grey.yozora.data.models.AiringEpisode
import java.time.Clock
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/**
 * Made-up weekly schedule for checking the Schedule UI. Every day has four episodes at the
 * times from the design, and the lineup rotates so each day looks different.
 * Delete this and bind the AniList airing schedule instead when the data layer lands.
 */
@Singleton
class SampleScheduleRepository @Inject constructor(
    private val clock: Clock,
) : ScheduleRepository {

    override fun episodesOn(date: LocalDate): Flow<List<AiringEpisode>> = flowOf(
        Slots.mapIndexed { slot, time ->
            val show = Shows[Math.floorMod(date.toEpochDay().toInt() + slot, Shows.size)]
            AiringEpisode(
                // Unique per day and slot, stable across calls.
                id = date.toEpochDay() * 10 + slot,
                title = show.title,
                cover = show.cover,
                // One episode a week, so the number moves with the date.
                episode = show.firstEpisode + Math.floorDiv(date.toEpochDay(), 7L).toInt() % 6,
                airsAt = date.atTime(time).atZone(clock.zone).toInstant(),
                // The first slot of every day starts with its reminder on, to show both states.
                reminder = slot == 0,
            )
        },
    )

    private class Show(val title: String, val cover: Int, val firstEpisode: Int)

    private companion object {
        val Slots = listOf(LocalTime.of(9, 30), LocalTime.of(12, 20), LocalTime.of(14, 20), LocalTime.of(18, 0))

        val Shows = listOf(
            Show("My Hero Academia", R.drawable.onboarding_poster_3, 12),
            Show("Jujutsu Kaisen", R.drawable.onboarding_poster_4, 8),
            Show("Black Clover", R.drawable.onboarding_poster_1, 8),
            Show("Mashle", R.drawable.onboarding_poster_2, 3),
            Show("One Piece", R.drawable.onboarding_poster_7, 1090),
            Show("Demon Slayer", R.drawable.onboarding_poster_8, 19),
            Show("Dragon Ball Super", R.drawable.onboarding_poster_6, 40),
        )
    }
}
