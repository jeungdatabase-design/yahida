package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.remote.YahidaJson
import com.example.domain.model.ThemeMode
import com.example.domain.model.User
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "yahida_prefs")

data class SessionState(
    val accessToken: String = "",
    val refreshToken: String = "",
    val userId: String = "",
    val sessionStartedAt: Long = 0L,
    val lastSyncAt: Long = 0L,
    val cachedMe: User? = null
)

class SessionPreferences(private val context: Context) {
    private object Keys {
        val ACCESS_TOKEN = stringPreferencesKey("access_token")
        val REFRESH_TOKEN = stringPreferencesKey("refresh_token")
        val USER_ID = stringPreferencesKey("user_id")
        val SESSION_STARTED_AT = longPreferencesKey("session_started_at")
        val LAST_SYNC_AT = longPreferencesKey("last_sync_at")
        val CACHED_ME = stringPreferencesKey("cached_me")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LOCKOUT_COUNT = intPreferencesKey("lockout_count")
        val LOCKOUT_UNTIL = longPreferencesKey("lockout_until")
    }

    val sessionFlow: Flow<SessionState> = context.dataStore.data.map { prefs ->
        val cachedJson = prefs[Keys.CACHED_ME]
        val cachedUser = if (!cachedJson.isNullOrBlank()) {
            runCatching { userAdapter.fromJson(cachedJson) }.getOrNull()
        } else null
        SessionState(
            accessToken = prefs[Keys.ACCESS_TOKEN].orEmpty(),
            refreshToken = prefs[Keys.REFRESH_TOKEN].orEmpty(),
            userId = prefs[Keys.USER_ID].orEmpty(),
            sessionStartedAt = prefs[Keys.SESSION_STARTED_AT] ?: 0L,
            lastSyncAt = prefs[Keys.LAST_SYNC_AT] ?: 0L,
            cachedMe = cachedUser
        )
    }.distinctUntilChanged()

    val themeModeFlow: Flow<ThemeMode> = context.dataStore.data
        .map { prefs -> ThemeMode.fromKey(prefs[Keys.THEME_MODE]) }
        .distinctUntilChanged()

    suspend fun getSessionSnapshot(): SessionState = sessionFlow.first()

    suspend fun saveSession(
        accessToken: String,
        refreshToken: String,
        user: User,
        startedAt: Long
    ) {
        context.dataStore.edit { prefs ->
            prefs[Keys.ACCESS_TOKEN] = accessToken
            prefs[Keys.REFRESH_TOKEN] = refreshToken
            prefs[Keys.USER_ID] = user.id
            prefs[Keys.SESSION_STARTED_AT] = startedAt
            prefs[Keys.CACHED_ME] = userAdapter.toJson(user)
        }
    }

    suspend fun updateTokens(accessToken: String, refreshToken: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.ACCESS_TOKEN] = accessToken
            if (refreshToken.isNotBlank()) prefs[Keys.REFRESH_TOKEN] = refreshToken
        }
    }

    suspend fun updateCachedUser(user: User) {
        context.dataStore.edit { prefs ->
            prefs[Keys.CACHED_ME] = userAdapter.toJson(user)
        }
    }

    suspend fun updateLastSync(timestamp: Long) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LAST_SYNC_AT] = timestamp
        }
    }

    suspend fun clearSession() {
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.ACCESS_TOKEN)
            prefs.remove(Keys.REFRESH_TOKEN)
            prefs.remove(Keys.USER_ID)
            prefs.remove(Keys.SESSION_STARTED_AT)
            prefs.remove(Keys.LAST_SYNC_AT)
            prefs.remove(Keys.CACHED_ME)
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.key
        }
    }

    suspend fun getLockout(): Pair<Int, Long> {
        val prefs = context.dataStore.data.first()
        return (prefs[Keys.LOCKOUT_COUNT] ?: 0) to (prefs[Keys.LOCKOUT_UNTIL] ?: 0L)
    }

    suspend fun recordFailedLogin(nowMs: Long): Long {
        var newUntil = 0L
        context.dataStore.edit { prefs ->
            val nextCount = (prefs[Keys.LOCKOUT_COUNT] ?: 0) + 1
            prefs[Keys.LOCKOUT_COUNT] = nextCount
            if (nextCount >= 5) {
                val penaltyMinutes = (nextCount - 4).coerceAtMost(10)
                newUntil = nowMs + 60_000L * penaltyMinutes
                prefs[Keys.LOCKOUT_UNTIL] = newUntil
            }
        }
        return newUntil
    }

    suspend fun clearLockout() {
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.LOCKOUT_COUNT)
            prefs.remove(Keys.LOCKOUT_UNTIL)
        }
    }

    private companion object {
        val userAdapter = YahidaJson.moshi.adapter(User::class.java)
    }
}
