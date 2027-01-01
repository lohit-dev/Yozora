package com.king_grey.yozora.data.models

enum class SkipType { Opening, Ending }

/** A stretch of one episode that can be jumped over, in player time. */
data class SkipSegment(val type: SkipType, val startMs: Long, val endMs: Long) {
    operator fun contains(positionMs: Long): Boolean = positionMs >= startMs && positionMs < endMs
}
