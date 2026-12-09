package com.example.data.remote

import com.squareup.moshi.Moshi
import okhttp3.Authenticator
import okhttp3.ConnectionPool
import okhttp3.Dispatcher
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.Route
import org.json.JSONArray
import org.json.JSONObject
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

class TokenHolder {
    @Volatile
    var accessToken: String = ""
    @Volatile
    var refreshToken: String = ""
    @Volatile
    var onTokenRefreshed: ((String, String) -> Unit)? = null
}

class SupabaseClient(val tokenHolder: TokenHolder) {
    val moshi: Moshi = YahidaJson.moshi

    private val errorAdapter = moshi.adapter(SupabaseErrorDto::class.java)

    private val httpDispatcher = Dispatcher().apply {
        maxRequests = 64
        maxRequestsPerHost = 24
    }

    private val connectionPool = ConnectionPool(16, 5, TimeUnit.MINUTES)

    private val refreshClient = OkHttpClient.Builder()
        .dispatcher(httpDispatcher)
        .connectionPool(connectionPool)
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    private val authInterceptor = Interceptor { chain ->
        val original = chain.request()
        val path = original.url.encodedPath
        val isPublicAuth = path.endsWith("/auth/v1/token") ||
            path.endsWith("/rpc/login_email_for") ||
            path.endsWith("/rpc/register_student")

        val token = if (!isPublicAuth && tokenHolder.accessToken.isNotBlank()) {
            tokenHolder.accessToken
        } else {
            SupabaseConfig.ANON_KEY
        }

        val request = original.newBuilder()
            .header("apikey", SupabaseConfig.ANON_KEY)
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/json")
            .build()
        chain.proceed(request)
    }

    private val refreshLock = Any()

    private val tokenAuthenticator = Authenticator { _: Route?, response: Response ->
        val path = response.request.url.encodedPath
        if (path.endsWith("/auth/v1/token") || path.endsWith("/auth/v1/logout")) {
            return@Authenticator null
        }
        val currentRefresh = tokenHolder.refreshToken
        if (currentRefresh.isBlank()) return@Authenticator null

        synchronized(refreshLock) {
            val existingAccess = tokenHolder.accessToken
            val usedHeader = response.request.header("Authorization")
            if (existingAccess.isNotBlank() && usedHeader != "Bearer $existingAccess") {
                return@synchronized response.request.newBuilder()
                    .header("Authorization", "Bearer $existingAccess")
                    .build()
            }

            val refreshBody = JSONObject()
                .put("refresh_token", tokenHolder.refreshToken)
                .toString()
                .toRequestBody(JSON_MEDIA_TYPE)

            val refreshReq = Request.Builder()
                .url("${SupabaseConfig.BASE_URL}auth/v1/token?grant_type=refresh_token")
                .post(refreshBody)
                .header("apikey", SupabaseConfig.ANON_KEY)
                .header("Authorization", "Bearer ${SupabaseConfig.ANON_KEY}")
                .header("Content-Type", "application/json")
                .build()

            val refreshResp = runCatching { refreshClient.newCall(refreshReq).execute() }.getOrNull()
                ?: return@synchronized null

            refreshResp.use { resp ->
                if (!resp.isSuccessful) return@synchronized null
                val bodyStr = resp.body?.string().orEmpty()
                val json = runCatching { JSONObject(bodyStr) }.getOrNull() ?: return@synchronized null
                val newAccess = json.optString("access_token")
                val newRefresh = json.optString("refresh_token", tokenHolder.refreshToken)
                if (newAccess.isBlank()) return@synchronized null
                tokenHolder.accessToken = newAccess
                tokenHolder.refreshToken = newRefresh
                tokenHolder.onTokenRefreshed?.invoke(newAccess, newRefresh)
                return@synchronized response.request.newBuilder()
                    .header("Authorization", "Bearer $newAccess")
                    .build()
            }
        }
    }

    private val okHttp = OkHttpClient.Builder()
        .dispatcher(httpDispatcher)
        .connectionPool(connectionPool)
        .addInterceptor(authInterceptor)
        .authenticator(tokenAuthenticator)
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    val api: SupabaseApi by lazy(LazyThreadSafetyMode.PUBLICATION) {
        Retrofit.Builder()
            .baseUrl(SupabaseConfig.BASE_URL)
            .client(okHttp)
            .addConverterFactory(MoshiConverterFactory.create(moshi).withNullSerialization())
            .build()
            .create(SupabaseApi::class.java)
    }

    fun parseError(response: retrofit2.Response<*>): String {
        val raw = runCatching { response.errorBody()?.string() }.getOrNull().orEmpty()
        if (raw.isNotBlank()) {
            val dto = runCatching { errorAdapter.fromJson(raw) }.getOrNull()
            val msg = dto?.message ?: dto?.errorDescription ?: dto?.msg ?: dto?.error
            if (!msg.isNullOrBlank()) return msg
        }
        return "Permintaan gagal (${response.code()})"
    }

    fun buildSaveExamBody(
        id: String?,
        title: String,
        courseId: String,
        openDate: String,
        untilDate: String?,
        dur: Int,
        rev: Boolean,
        qs: List<SaveExamQuestionDto>?
    ): RequestBody {
        val json = JSONObject().apply {
            put("p_id", id ?: JSONObject.NULL)
            put("p_title", title)
            put("p_course", courseId)
            put("p_open", openDate)
            put("p_until", untilDate?.takeIf { it.isNotBlank() } ?: JSONObject.NULL)
            put("p_dur", dur)
            put("p_rev", rev)
            if (qs == null) {
                put("p_qs", JSONObject.NULL)
            } else {
                val arr = JSONArray()
                qs.forEach { q ->
                    arr.put(JSONObject().apply {
                        put("q", q.q)
                        put("o", JSONArray(q.o))
                        put("a", q.a)
                    })
                }
                put("p_qs", arr)
            }
        }
        return json.toString().toRequestBody(JSON_UTF8_MEDIA_TYPE)
    }

    private companion object {
        val JSON_MEDIA_TYPE = "application/json".toMediaType()
        val JSON_UTF8_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    }
}
