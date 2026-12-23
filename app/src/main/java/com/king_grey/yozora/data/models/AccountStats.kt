package com.king_grey.yozora.data.models

import java.time.Instant

/** The signed-in user's totals, and when AniList last gave them. */
data class AccountStats(
    val watched: Int,
    val completed: Int,
    val hours: Long,
    val syncedAt: Instant,
)
