package com.king_grey.yozora.data.models

import java.time.Instant
import kotlinx.serialization.Serializable

/**
 * One episode on the Schedule: which show, which episode and when it airs.
 * [id] is the airing slot, [titleId] the show it belongs to.
 * [reminder] is the saved reminder state; the screen can override it while the user taps.
 */
@Serializable
data class AiringEpisode(
    val id: Long,
    val titleId: Long,
    val title: String,
    val cover: String,
    val episode: Int,
    @Serializable(with = InstantAsMillis::class) val airsAt: Instant,
    val reminder: Boolean,
)
