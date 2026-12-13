package com.king_grey.yozora.data.repositories

import com.king_grey.yozora.data.models.HomeFeed
import kotlinx.coroutines.flow.Flow

/**
 * What Home shows. The last saved feed comes first when there is one and the fresh one follows, so Home opens at once;
 * [refresh] skips the saved feed and every in-memory copy (pull to refresh).
 * Fails with an IOException only when there is neither a saved feed nor a connection.
 */
interface HomeRepository {
    fun feed(refresh: Boolean = false): Flow<HomeFeed>
}
