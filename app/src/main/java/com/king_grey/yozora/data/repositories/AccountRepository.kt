package com.king_grey.yozora.data.repositories

import com.king_grey.yozora.data.local.AccountStore
import com.king_grey.yozora.data.local.SnapshotStore
import com.king_grey.yozora.data.models.Account
import com.king_grey.yozora.data.remote.anilist.AniListClient
import com.king_grey.yozora.data.remote.anilist.dto.ViewerResponse
import com.king_grey.yozora.data.remote.anilist.queries.ViewerQuery
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.json.JsonObject

/** Who is signed in. Null means browsing without an account. */
@Singleton
class AccountRepository @Inject constructor(
    private val store: AccountStore,
    private val client: AniListClient,
    private val snapshots: SnapshotStore,
) {
    val account: Flow<Account?> = store.account

    /**
     * Keeps [token] and fetches the profile it belongs to. The user counts as signed in only once
     * the profile is saved; if it cannot be fetched the token is dropped again and an IOException is thrown.
     */
    suspend fun signIn(token: String) {
        store.saveToken(token)
        try {
            val viewer = client.query(ViewerQuery, JsonObject(emptyMap()), ViewerResponse.serializer(), authorized = true).viewer
            store.saveAccount(Account(viewer.id, viewer.name, viewer.avatar?.large))
        } catch (e: IOException) {
            store.clear()
            throw e
        }
    }

    suspend fun signOut() {
        store.clear()
        // The saved lists and the personal Home feed belong to the account that just left.
        snapshots.clear("library_")
        snapshots.clear("home_")
    }
}
