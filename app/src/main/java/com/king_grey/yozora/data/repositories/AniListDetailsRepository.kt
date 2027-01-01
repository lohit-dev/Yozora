package com.king_grey.yozora.data.repositories

import com.king_grey.yozora.data.remote.anilist.mapping.toRecommended
import com.king_grey.yozora.data.remote.anilist.dto.SimilarResponse
import com.king_grey.yozora.data.remote.anilist.queries.SimilarQuery
import com.king_grey.yozora.data.models.ActorDetails
import com.king_grey.yozora.data.models.CastPage
import com.king_grey.yozora.data.models.CharacterDetails
import com.king_grey.yozora.data.models.Friend
import com.king_grey.yozora.data.models.TitleDetails
import com.king_grey.yozora.data.remote.anilist.AniListClient
import com.king_grey.yozora.data.remote.anilist.AniListException
import com.king_grey.yozora.data.remote.anilist.dto.CastResponse
import com.king_grey.yozora.data.remote.anilist.dto.CharacterResponse
import com.king_grey.yozora.data.remote.anilist.dto.StaffResponse
import com.king_grey.yozora.data.remote.anilist.dto.DetailsResponse
import com.king_grey.yozora.data.remote.anilist.mapping.toActor
import com.king_grey.yozora.data.remote.anilist.mapping.toWatchStatus
import com.king_grey.yozora.data.remote.anilist.mapping.toCastPage
import com.king_grey.yozora.data.remote.anilist.mapping.toCharacter
import com.king_grey.yozora.data.remote.anilist.mapping.toDetails
import com.king_grey.yozora.data.remote.anilist.queries.CastQuery
import com.king_grey.yozora.data.remote.anilist.queries.CharacterQuery
import com.king_grey.yozora.data.remote.anilist.queries.StaffQuery
import com.king_grey.yozora.data.remote.anilist.dto.FriendsResponse
import com.king_grey.yozora.data.remote.anilist.queries.DetailsQuery
import com.king_grey.yozora.data.remote.anilist.queries.FriendsQuery
import java.time.Clock
import java.time.Duration
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

@Singleton
class AniListDetailsRepository @Inject constructor(
    private val client: AniListClient,
    private val clock: Clock,
    private val logos: LogoRepository,
) : DetailsRepository {

    private class Cached(val at: Instant, val details: TitleDetails)

    /** The 32 shows opened most recently, least recent dropped first. */
    private val cache = object : LinkedHashMap<Long, Cached>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Long, Cached>) = size > MaxCached
    }

    override suspend fun details(id: Long, refresh: Boolean): TitleDetails {
        val now = clock.instant()
        if (!refresh) {
            synchronized(cache) { cache[id] }?.takeIf { Duration.between(it.at, now) < Fresh }?.let { return it.details }
        }
        val reply = client.query(DetailsQuery, buildJsonObject { put("id", id) }, DetailsResponse.serializer())
        val details = reply.media.toDetails() ?: throw AniListException("AniList has no title for show $id")
        val complete = details.copy(logo = logos.logo(id, reply.media.format))
        synchronized(cache) { cache[id] = Cached(now, complete) }
        return complete
    }

    override suspend fun similar(id: Long, page: Int): SimilarPage {
        val media = client.query(
            SimilarQuery,
            buildJsonObject {
                put("id", id)
                put("page", page)
            },
            SimilarResponse.serializer(),
        ).media
        val found = media.recommendations
        return SimilarPage(
            items = found?.nodes.orEmpty().toRecommended(owned = emptySet()),
            hasNext = found?.pageInfo?.hasNextPage == true,
            genres = media.genres,
        )
    }

    override suspend fun cast(id: Long, page: Int): CastPage {
        val reply = client.query(
            CastQuery,
            buildJsonObject {
                put("id", id)
                put("page", page)
            },
            CastResponse.serializer(),
        )
        return reply.toCastPage()
    }

    override suspend fun friends(id: Long): List<Friend> {
        val reply = client.query(FriendsQuery, buildJsonObject { put("id", id) }, FriendsResponse.serializer(), authorized = true)
        return reply.page.mediaList.mapNotNull { entry ->
            entry.user?.let {
                Friend(
                    id = it.id,
                    name = it.name,
                    avatar = it.avatar?.large,
                    status = entry.status?.toWatchStatus(),
                    // AniList stores 0 for "not scored".
                    score = entry.score?.takeIf { score -> score > 0 },
                    progress = entry.progress ?: 0,
                )
            }
        }.distinctBy { it.id }
    }

    override suspend fun character(id: Long): CharacterDetails {
        val reply = client.query(CharacterQuery, buildJsonObject { put("id", id) }, CharacterResponse.serializer())
        return reply.character?.let { it.toCharacter() }
            ?: throw AniListException("AniList has no character $id")
    }

    override suspend fun actor(id: Long, page: Int): ActorDetails {
        val reply = client.query(
            StaffQuery,
            buildJsonObject {
                put("id", id)
                put("page", page)
            },
            StaffResponse.serializer(),
        )
        return reply.staff?.let { it.toActor() }
            ?: throw AniListException("AniList has no person $id")
    }

    private companion object {
        const val MaxCached = 32
        val Fresh: Duration = Duration.ofMinutes(10)
    }
}
