package com.king_grey.yozora.data.repositories

import com.king_grey.yozora.data.models.HomeTitle
import com.king_grey.yozora.data.models.ActorDetails
import com.king_grey.yozora.data.models.CastPage
import com.king_grey.yozora.data.models.CharacterDetails
import com.king_grey.yozora.data.models.Friend
import com.king_grey.yozora.data.models.TitleDetails

/** [genres] are the show's own, for going on once [hasNext] is false. */
data class SimilarPage(val items: List<HomeTitle>, val hasNext: Boolean, val genres: List<String>)

/**
 * One show's page. A show opened in the last few minutes comes back at once (so going back and forth between
 * "more like this" titles is instant); [refresh] skips that copy. Fails with an IOException when AniList cannot be reached.
 */
interface DetailsRepository {
    suspend fun details(id: Long, refresh: Boolean = false): TitleDetails

    /** One page (from 1) of what people who liked the show also liked. */
    suspend fun similar(id: Long, page: Int): SimilarPage

    /** One page (from 1) of the show's whole cast, for the Cast screen. */
    suspend fun cast(id: Long, page: Int): CastPage

    /** Followed users who have the show on their list, latest first. Fails with an IOException; needs a signed-in user. */
    suspend fun friends(id: Long): List<Friend>

    /** A character's page; fails with an IOException when AniList has none. */
    suspend fun character(id: Long): CharacterDetails

    /** One page (from 1) of a voice actor's page, 25 roles each; fails with an IOException when AniList has none. */
    suspend fun actor(id: Long, page: Int = 1): ActorDetails
}
