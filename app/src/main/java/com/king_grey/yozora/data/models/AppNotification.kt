package com.king_grey.yozora.data.models

import java.time.Instant
import kotlinx.serialization.Serializable

/** Why something is in the notifications list. */
enum class NotificationKind { Episode, Season, Reminder }

/** One entry in the notifications list. A slot can have both an episode notice and a reminder. */
@Serializable
data class AppNotification(
    val id: Long,
    val kind: NotificationKind,
    val titleId: Long,
    val title: String,
    val cover: String,
    val episode: Int,
    @Serializable(with = InstantAsMillis::class) val at: Instant,
)

fun AiringEpisode.toNotification(kind: NotificationKind) =
    AppNotification(id, kind, titleId, title, cover, episode, airsAt)

/**
 * What the episodes that just aired are worth telling about: every episode of a show in [watching],
 * and the first episode of a show in [planning].
 */
fun notificationsFor(aired: List<AiringEpisode>, watching: Set<Long>, planning: Set<Long>): List<AppNotification> =
    aired.mapNotNull { episode ->
        when {
            episode.titleId in watching -> episode.toNotification(NotificationKind.Episode)
            episode.titleId in planning && episode.episode == 1 -> episode.toNotification(NotificationKind.Season)
            else -> null
        }
    }

/** Keeps each slot/kind once, while allowing a reminder and an airing notice for the same slot. */
fun unseenNotifications(
    existing: List<AppNotification>,
    incoming: List<AppNotification>,
): List<AppNotification> {
    val known = existing.mapTo(HashSet()) { it.id to it.kind }
    return incoming.filter { (it.id to it.kind) !in known }.distinctBy { it.id to it.kind }
}
