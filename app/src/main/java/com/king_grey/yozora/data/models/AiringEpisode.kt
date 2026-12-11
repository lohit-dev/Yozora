package com.king_grey.yozora.data.models

import androidx.annotation.DrawableRes
import java.time.Instant

/**
 * One episode on the Schedule: which show, which episode and when it airs.
 * [reminder] is the saved reminder state; the screen can override it while the user taps.
 */
data class AiringEpisode(
    val id: Long,
    val title: String,
    @DrawableRes val cover: Int,
    val episode: Int,
    val airsAt: Instant,
    val reminder: Boolean,
)
