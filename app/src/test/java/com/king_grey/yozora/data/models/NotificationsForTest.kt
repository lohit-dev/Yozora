package com.king_grey.yozora.data.models

import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Test

class NotificationsForTest {
    private fun airing(id: Long, title: Long, episode: Int) =
        AiringEpisode(id, title, "Show $title", "", episode, Instant.ofEpochSecond(id), reminder = false)

    @Test
    fun `a watched show is announced every episode`() {
        val found = notificationsFor(listOf(airing(1, 10, 5)), watching = setOf(10L), planning = emptySet())
        assertEquals(listOf(NotificationKind.Episode), found.map { it.kind })
    }

    @Test
    fun `a planned show is announced only when it starts`() {
        val aired = listOf(airing(1, 20, 1), airing(2, 20, 2))
        val found = notificationsFor(aired, watching = emptySet(), planning = setOf(20L))
        assertEquals(listOf(1L to NotificationKind.Season), found.map { it.id to it.kind })
    }

    @Test
    fun `a show on neither list is left out`() {
        assertEquals(emptyList<AppNotification>(), notificationsFor(listOf(airing(1, 30, 1)), setOf(10L), setOf(20L)))
    }

    @Test
    fun `a reminder and an airing notice can both be saved for one episode`() {
        val episode = airing(1, 10, 1)
        val airingNotice = episode.toNotification(NotificationKind.Episode)
        val reminder = episode.toNotification(NotificationKind.Reminder)

        assertEquals(listOf(reminder), unseenNotifications(listOf(airingNotice), listOf(reminder, reminder)))
        assertEquals(emptyList<AppNotification>(), unseenNotifications(listOf(reminder), listOf(reminder)))
    }
}
