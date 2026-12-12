package com.king_grey.yozora.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.king_grey.yozora.data.models.Account
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

private val Context.accountStore: DataStore<Preferences> by preferencesDataStore(name = "account")

/** The AniList access token and the profile it belongs to, kept on the device. */
@Singleton
class AccountStore @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val store = context.applicationContext.accountStore

    private val prefs: Flow<Preferences> = store.data.catch { if (it is IOException) emit(emptyPreferences()) else throw it }

    val token: Flow<String?> = prefs.map { it[Keys.Token] }.distinctUntilChanged()

    /** Null until a token has been saved and its profile fetched. */
    val account: Flow<Account?> = prefs.map { prefs ->
        val id = prefs[Keys.Id]
        val name = prefs[Keys.Name]
        if (prefs[Keys.Token] == null || id == null || name == null) null else Account(id, name, prefs[Keys.Avatar])
    }.distinctUntilChanged()

    suspend fun saveToken(token: String) {
        store.edit { it[Keys.Token] = token }
    }

    suspend fun saveAccount(account: Account) {
        store.edit {
            it[Keys.Id] = account.id
            it[Keys.Name] = account.name
            if (account.avatar != null) it[Keys.Avatar] = account.avatar else it.remove(Keys.Avatar)
        }
    }

    suspend fun clear() {
        store.edit { it.clear() }
    }

    private object Keys {
        val Token = stringPreferencesKey("token")
        val Id = longPreferencesKey("id")
        val Name = stringPreferencesKey("name")
        val Avatar = stringPreferencesKey("avatar")
    }
}
