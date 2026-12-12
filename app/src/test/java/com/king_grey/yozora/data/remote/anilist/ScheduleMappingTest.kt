package com.king_grey.yozora.data.remote.anilist

import com.king_grey.yozora.data.remote.anilist.dto.ScheduleResponse
import com.king_grey.yozora.data.remote.anilist.mapping.groupedByDay
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScheduleMappingTest {

    private val json = Json { ignoreUnknownKeys = true; explicitNulls = false }
    private val zone: ZoneId = ZoneOffset.UTC
    private val monday = LocalDate.of(2026, 12, 14)
    private val days = List(3) { monday.plusDays(it.toLong()) }

    // 2026-12-14 09:30 UTC, 2026-12-14 03:00 UTC, 2026-12-15 12:00 UTC, an adult title and a slot with no media.
    private val reply = """
        {"Page":{"pageInfo":{"hasNextPage":false,"total":99},"airingSchedules":[
          {"id":1,"episode":5,"airingAt":1797240600,"media":{"id":10,"isAdult":false,"title":{"romaji":"Shingeki","english":"Attack on Titan"},"coverImage":{"large":"https://img/a.jpg"}}},
          {"id":2,"episode":2,"airingAt":1797217200,"media":{"id":11,"isAdult":false,"title":{"romaji":"Only Romaji","english":null},"coverImage":null}},
          {"id":3,"episode":9,"airingAt":1797336000,"media":{"id":12,"isAdult":false,"title":{"romaji":"Tuesday Show"},"coverImage":{"large":"https://img/c.jpg"}}},
          {"id":4,"episode":1,"airingAt":1797240600,"media":{"id":13,"isAdult":true,"title":{"romaji":"Hidden"}}},
          {"id":5,"episode":1,"airingAt":1797240600,"media":null}
        ]}}
    """.trimIndent()

    @Test
    fun groupsByDayEarliestFirstAndKeepsEmptyDays() {
        val byDay = json.decodeFromString<ScheduleResponse>(reply).page.airingSchedules.groupedByDay(days, zone)

        assertEquals(days, byDay.keys.toList())
        assertEquals(listOf(11L, 10L), byDay.getValue(monday).map { it.titleId })
        assertEquals(listOf(12L), byDay.getValue(monday.plusDays(1)).map { it.titleId })
        assertTrue(byDay.getValue(monday.plusDays(2)).isEmpty())
    }

    @Test
    fun prefersEnglishTitleAndFallsBackToRomajiAndEmptyCover() {
        val first = json.decodeFromString<ScheduleResponse>(reply).page.airingSchedules.groupedByDay(days, zone).getValue(monday)

        assertEquals(listOf("Only Romaji", "Attack on Titan"), first.map { it.title })
        assertEquals(listOf("", "https://img/a.jpg"), first.map { it.cover })
        assertEquals(listOf(2, 5), first.map { it.episode })
    }
}
