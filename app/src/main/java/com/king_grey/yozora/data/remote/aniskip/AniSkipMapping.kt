package com.king_grey.yozora.data.remote.aniskip

import com.king_grey.yozora.data.models.SkipSegment
import com.king_grey.yozora.data.models.SkipType

/** The opening and ending in the order they play. Other kinds, and intervals that end before they start, are dropped. */
fun SkipTimesResponse.toSegments(): List<SkipSegment> = results.mapNotNull { it.toSegment() }.sortedBy { it.startMs }

private fun SkipTimeDto.toSegment(): SkipSegment? {
    val type = when (skipType) {
        "op" -> SkipType.Opening
        "ed" -> SkipType.Ending
        else -> return null
    }
    if (interval.endTime <= interval.startTime) return null
    return SkipSegment(type, (interval.startTime * 1000).toLong(), (interval.endTime * 1000).toLong())
}
