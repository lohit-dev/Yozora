package com.king_grey.yozora.data.repositories

import com.king_grey.yozora.data.models.HomeFeed
import kotlinx.coroutines.flow.Flow

/** What Home shows. Fails with an IOException when AniList cannot be reached. */
interface HomeRepository {
    fun feed(): Flow<HomeFeed>
}
