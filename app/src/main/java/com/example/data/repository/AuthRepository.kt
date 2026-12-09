package com.example.data.repository

import com.example.data.local.SessionPreferences
import com.example.data.local.YahidaDao
import com.example.data.remote.AuthTokenRequest
import com.example.data.remote.LoginEmailRpcRequest
import com.example.data.remote.ProfileDto
import com.example.data.remote.RefreshTokenRequest
import com.example.data.remote.RegisterStudentRpcRequest
import com.example.data.remote.SupabaseClient
import com.example.data.remote.SupabaseConfig
import com.example.data.remote.UpdatePasswordRequest
import com.example.domain.model.ThemeMode
import com.example.domain.model.User
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlin.math.ceil

sealed class AuthResult {
    data class Success(val user: User) : AuthResult()
    data class Error(val message: String) : AuthResult()
}

class AuthRepository(
    private val client: SupabaseClient,
    private val prefs: SessionPreferences,
    private val dao: YahidaDao
) {
    private val api = client.api
    private val repoScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val themeModeFlow: Flow<ThemeMode> = prefs.themeModeFlow
    val sessionFlow = prefs.sessionFlow

    init {
        client.tokenHolder.onTokenRefreshed = { access, refresh ->
            repoScope.launch {
                prefs.updateTokens(access, refresh)
            }
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        prefs.setThemeMode(mode)
    }

    suspend fun restoreSession(isOnline: Boolean): User? {
        val snapshot = prefs.getSessionSnapshot()
        if (snapshot.accessToken.isBlank() || snapshot.userId.isBlank()) return null

        val age = System.currentTimeMillis() - snapshot.sessionStartedAt
        if (age >= SupabaseConfig.SESSION_MAX_AGE_MS) {
            signOutLocalOnly()
            return null
        }

        client.tokenHolder.accessToken = snapshot.accessToken
        client.tokenHolder.refreshToken = snapshot.refreshToken

        val cached = snapshot.cachedMe
        if (!isOnline && cached != null) {
            return cached
        }

        if (isOnline && snapshot.refreshToken.isNotBlank()) {
            // Validate or refresh profile silently; if cached exists, return fast and let hydrate update
            if (cached != null) return cached

            val profResp = runCatching { api.getProfileById("eq.${snapshot.userId}") }.getOrNull()
            val prof = profResp?.body()?.firstOrNull()
            if (prof != null && prof.status == "active") {
                val user = prof.toUser()
                prefs.updateCachedUser(user)
                return user
            }

            // Try refresh token if profile call failed with 401
            val refResp = runCatching {
                api.refreshToken(RefreshTokenRequest(snapshot.refreshToken))
            }.getOrNull()
            if (refResp != null && refResp.isSuccessful) {
                val body = refResp.body()
                if (body != null) {
                    client.tokenHolder.accessToken = body.accessToken
                    val newRefresh = body.refreshToken ?: snapshot.refreshToken
                    client.tokenHolder.refreshToken = newRefresh
                    prefs.updateTokens(body.accessToken, newRefresh)
                    val p2 = runCatching { api.getProfileById("eq.${snapshot.userId}") }.getOrNull()
                        ?.body()?.firstOrNull()
                    if (p2 != null && p2.status == "active") {
                        val u = p2.toUser()
                        prefs.updateCachedUser(u)
                        return u
                    }
                }
            }
            if (cached == null) {
                signOutLocalOnly()
            }
        }
        return cached
    }

    suspend fun login(nis: String, password: String): AuthResult {
        val now = System.currentTimeMillis()
        val (_, lockoutUntil) = prefs.getLockout()
        if (lockoutUntil > now) {
            val sec = ceil((lockoutUntil - now) / 1000.0).toInt()
            return AuthResult.Error("Terlalu banyak percobaan. Coba lagi dalam $sec detik.")
        }

        val cleanNis = nis.trim()
        if (cleanNis.isEmpty() || password.isEmpty()) {
            return AuthResult.Error("NIS dan kata sandi wajib diisi.")
        }

        return try {
            val emailResp = api.loginEmailFor(LoginEmailRpcRequest(cleanNis))
            val email = if (emailResp.isSuccessful) emailResp.body() else null
            if (email.isNullOrBlank()) {
                prefs.recordFailedLogin(now)
                return AuthResult.Error("NIS atau kata sandi salah.")
            }

            val tokenResp = api.signInWithPassword(AuthTokenRequest(email = email, password = password))
            val tokenBody = tokenResp.body()
            if (!tokenResp.isSuccessful || tokenBody == null || tokenBody.user == null) {
                prefs.recordFailedLogin(now)
                return AuthResult.Error("NIS atau kata sandi salah.")
            }

            val uid = tokenBody.user.id
            client.tokenHolder.accessToken = tokenBody.accessToken
            client.tokenHolder.refreshToken = tokenBody.refreshToken.orEmpty()

            val profileResp = api.getProfileById("eq.$uid")
            val profile = if (profileResp.isSuccessful) profileResp.body()?.firstOrNull() else null
            if (profile == null || profile.status == "pending" || profile.status != "active") {
                runCatching { api.signOut() }
                client.tokenHolder.accessToken = ""
                client.tokenHolder.refreshToken = ""
                return AuthResult.Error("Akunmu menunggu persetujuan guru atau nonaktif.")
            }

            val user = profile.toUser()
            prefs.clearLockout()
            prefs.saveSession(
                accessToken = tokenBody.accessToken,
                refreshToken = tokenBody.refreshToken.orEmpty(),
                user = user,
                startedAt = System.currentTimeMillis()
            )
            AuthResult.Success(user)
        } catch (e: Exception) {
            AuthResult.Error("Gagal terhubung ke server. Periksa koneksi internetmu.")
        }
    }

    suspend fun registerStudent(name: String, nis: String, kelas: String, pass: String): AuthResult {
        val cleanName = name.trim()
        val cleanNis = nis.trim()
        if (cleanName.isEmpty() || cleanNis.isEmpty()) {
            return AuthResult.Error("Nama dan NIS wajib diisi.")
        }
        if (pass.length < 6) {
            return AuthResult.Error("Kata sandi minimal 6 karakter.")
        }
        return try {
            val resp = api.registerStudent(
                RegisterStudentRpcRequest(
                    name = cleanName,
                    nis = cleanNis,
                    kelas = kelas,
                    pass = pass
                )
            )
            if (!resp.isSuccessful) {
                AuthResult.Error(client.parseError(resp))
            } else {
                AuthResult.Success(
                    User(
                        id = "",
                        role = "siswa",
                        name = cleanName,
                        nis = cleanNis,
                        kelas = kelas,
                        status = "pending"
                    )
                )
            }
        } catch (e: Exception) {
            AuthResult.Error("Gagal mengirim pendaftaran. Periksa koneksi internetmu.")
        }
    }

    suspend fun changeFirstPassword(newPass: String): Result<Unit> {
        if (newPass.length < 6) return Result.failure(IllegalArgumentException("Kata sandi minimal 6 karakter"))
        if (newPass in listOf("guru123", "siswa123", "123456")) {
            return Result.failure(IllegalArgumentException("Pilih kata sandi yang berbeda dari bawaan"))
        }
        return try {
            val upd = api.updateUserPassword(UpdatePasswordRequest(newPass))
            if (!upd.isSuccessful) return Result.failure(IllegalStateException(client.parseError(upd)))
            val mark = api.markPasswordChanged()
            if (!mark.isSuccessful) return Result.failure(IllegalStateException(client.parseError(mark)))
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(IllegalStateException("Gagal memperbarui kata sandi: ${e.message}"))
        }
    }

    suspend fun changePassword(email: String, oldPass: String, newPass: String): Result<Unit> {
        if (newPass.length < 6) return Result.failure(IllegalArgumentException("Kata sandi baru minimal 6 karakter"))
        return try {
            val verify = api.signInWithPassword(AuthTokenRequest(email = email, password = oldPass))
            if (!verify.isSuccessful || verify.body() == null) {
                return Result.failure(IllegalArgumentException("Kata sandi lama salah"))
            }
            val tokenBody = verify.body()!!
            client.tokenHolder.accessToken = tokenBody.accessToken
            tokenBody.refreshToken?.let { client.tokenHolder.refreshToken = it }
            prefs.updateTokens(tokenBody.accessToken, tokenBody.refreshToken.orEmpty())

            val upd = api.updateUserPassword(UpdatePasswordRequest(newPass))
            if (!upd.isSuccessful) return Result.failure(IllegalStateException(client.parseError(upd)))
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(IllegalStateException("Gagal mengubah kata sandi. Periksa koneksi internet."))
        }
    }

    suspend fun logout() {
        runCatching { api.signOut() }
        signOutLocalOnly()
    }

    private suspend fun signOutLocalOnly() {
        client.tokenHolder.accessToken = ""
        client.tokenHolder.refreshToken = ""
        prefs.clearSession()
        dao.clearAllData()
    }
}

fun ProfileDto.toUser(): User = User(
    id = id,
    role = role,
    name = name,
    nis = nis.orEmpty(),
    kelas = kelas.orEmpty(),
    status = status ?: "active",
    email = loginEmail.orEmpty(),
    mustChange = mustChange == true,
    isAdmin = isAdmin == true,
    lastCourse = lastCourse
)
