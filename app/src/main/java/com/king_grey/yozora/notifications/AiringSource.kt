package com.king_grey.yozora.notifications

import com.king_grey.yozora.data.models.AiringEpisode
import com.king_grey.yozora.data.remote.anilist.AniListClient
import com.king_grey.yozora.data.remote.anilist.dto.AiringSlot
import com.king_grey.yozora.data.remote.anilist.dto.ScheduleResponse
import com.king_grey.yozora.data.remote.anilist.mapping.toEpisodes
import com.king_grey.yozora.data.remote.anilist.queries.TitleAiringQuery
import java.time.Instant
import javax.inject.Inject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray

/** When the episodes of particular shows air. */
class AiringSource @Inject constructor(private val client: AniListClient) {

    /** Episodes of [titleIds] airing after [from] and up to [to]. */
    suspend fun between(titleIds: Set<Long>, from: Instant, to: Instant): List<AiringEpisode> {
        if (titleIds.isEmpty()) return emptyList()
        val slots = ArrayList<AiringSlot>()
        var page = 1
        do {
            val response = client.query(
                query = TitleAiringQuery,
                variables = buildJsonObject {
                    putJsonArray("ids") { titleIds.forEach { add(JsonPrimitive(it)) } }
                    put("from", from.epochSecond)
                    put("to", to.epochSecond + 1)
                    put("page", page)
                },
                serializer = ScheduleResponse.serializer(),
            ).page
            slots += response.airingSchedules
            page++
        } while (response.pageInfo.hasNextPage && page <= MaxPages)
        return slots.toEpisodes()
    }

    private companion object {
        const val MaxPages = 5
    }
}
