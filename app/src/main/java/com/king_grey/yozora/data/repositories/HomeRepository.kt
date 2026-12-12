package com.king_grey.yozora.data.repositories

import com.king_grey.yozora.data.models.HomeFeed
import kotlinx.coroutines.flow.Flow

/** What Home shows. Sample data now; AniList and watch history later without touching the screen. */
interface HomeRepository {
    fun feed(): Flow<HomeFeed>
}
