package com.king_grey.yozora.data.remote

import com.king_grey.yozora.data.models.SkipSegment
import com.king_grey.yozora.data.models.SkipType
import com.king_grey.yozora.data.remote.aniskip.SkipTimesResponse
import com.king_grey.yozora.data.remote.aniskip.toSegments
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AniSkipMappingTest {

    private val json = Json { ignoreUnknownKeys = true; explicitNulls = false }

    @Test
    fun keepsOpeningAndEndingInPlayingOrder() {
        val reply = """{"found":true,"statusCode":200,"results":[
            {"interval":{"startTime":1321.01,"endTime":1401.16},"skipType":"ed","skipId":"a","episodeLength":1417.16},
            {"interval":{"startTime":90.5,"endTime":180.0},"skipType":"op"},
            {"interval":{"startTime":0,"endTime":30},"skipType":"recap"},
            {"interval":{"startTime":50,"endTime":40},"skipType":"op"}]}"""
        assertEquals(
            listOf(
                SkipSegment(SkipType.Opening, 90_500, 180_000),
                SkipSegment(SkipType.Ending, 1_321_010, 1_401_160),
            ),
            json.decodeFromString(SkipTimesResponse.serializer(), reply).toSegments(),
        )
    }

    @Test
    fun aSegmentEndsWhereTheShowCarriesOn() {
        val opening = SkipSegment(SkipType.Opening, 1_000, 2_000)
        assertTrue(1_000L in opening)
        assertFalse(2_000L in opening)
    }
}
