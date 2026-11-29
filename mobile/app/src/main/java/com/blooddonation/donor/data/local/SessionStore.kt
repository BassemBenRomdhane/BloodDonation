package com.blooddonation.donor.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.blooddonation.donor.data.model.Role
import com.blooddonation.donor.data.model.Session
import com.blooddonation.donor.util.TokenCipher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.sessionDataStore by preferencesDataStore(name = "session")

sealed interface SessionState {
    data object Loading : SessionState
    data object LoggedOut : SessionState
    data class LoggedIn(val session: Session) : SessionState
}

/**
 * Keeps the JWT (access + refresh token) between launches.
 * Both tokens are encrypted with a key kept in the Android Keystore (see [TokenCipher]) before it is written.
 */
class SessionStore(context: Context) {
    private val ds = context.sessionDataStore
    private val tokenKey = stringPreferencesKey("token")
    private val refreshKey = stringPreferencesKey("refresh_token")
    private val roleKey = stringPreferencesKey("role")
    private val nameKey = stringPreferencesKey("name")
    private val emailKey = stringPreferencesKey("email")

    val state: Flow<SessionState> = ds.data.map { p ->
        val token = TokenCipher.decrypt(p[tokenKey])
        val role = runCatching { Role.valueOf(p[roleKey].orEmpty()) }.getOrNull()
        val email = p[emailKey]
        // A session saved by an older version has no e-mail: ask the donor to log in again.
        if (token == null || role == null || email == null) SessionState.LoggedOut
        else SessionState.LoggedIn(Session(token, role, p[nameKey].orEmpty(), email, TokenCipher.decrypt(p[refreshKey]).orEmpty()))
    }

    suspend fun token(): String? = TokenCipher.decrypt(ds.data.first()[tokenKey])

    suspend fun refreshToken(): String? = TokenCipher.decrypt(ds.data.first()[refreshKey])

    /** Replaces both tokens after a successful refresh; the rest of the session (role, name, e-mail) is kept. */
    suspend fun saveTokens(access: String, refresh: String) {
        ds.edit {
            it[tokenKey] = TokenCipher.encrypt(access)
            it[refreshKey] = TokenCipher.encrypt(refresh)
        }
    }

    suspend fun save(s: Session) {
        ds.edit {
            it[tokenKey] = TokenCipher.encrypt(s.token)
            it[refreshKey] = TokenCipher.encrypt(s.refreshToken)
            it[roleKey] = s.role.name
            it[nameKey] = s.fullName
            it[emailKey] = s.email
        }
    }

    suspend fun updateName(name: String) {
        ds.edit { it[nameKey] = name }
    }

    suspend fun clear() {
        ds.edit { it.clear() }
    }
}
