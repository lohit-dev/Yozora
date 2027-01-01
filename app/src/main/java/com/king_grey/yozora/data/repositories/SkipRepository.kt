package com.king_grey.yozora.data.repositories

import com.king_grey.yozora.data.models.SkipSegment

/** Where the opening and ending of an episode are. */
interface SkipRepository {
    /**
     * For [episode] of AniList show [titleId], in a video [durationMs] long. Empty when nobody has timed it
     * or it could not be fetched, so playback never depends on it.
     */
    suspend fun segments(titleId: Long, episode: Int, durationMs: Long): List<SkipSegment>
}
