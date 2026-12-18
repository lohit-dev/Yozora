package com.king_grey.yozora.data.repositories

import com.king_grey.yozora.data.models.ActorDetails
import com.king_grey.yozora.data.models.CastPage
import com.king_grey.yozora.data.models.CharacterDetails
import com.king_grey.yozora.data.models.TitleDetails

/**
 * One show's page. A show opened in the last few minutes comes back at once (so going back and forth between
 * "more like this" titles is instant); [refresh] skips that copy. Fails with an IOException when AniList cannot be reached.
 */
interface DetailsRepository {
    suspend fun details(id: Long, refresh: Boolean = false): TitleDetails

    /** One page (from 1) of the show's whole cast, for the Cast screen. */
    suspend fun cast(id: Long, page: Int): CastPage

    /** A character's page; fails with an IOException when AniList has none. */
    suspend fun character(id: Long): CharacterDetails

    /** A voice actor's page; fails with an IOException when AniList has none. */
    suspend fun actor(id: Long): ActorDetails
}
