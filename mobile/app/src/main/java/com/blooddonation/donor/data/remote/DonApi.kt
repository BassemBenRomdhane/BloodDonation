package com.blooddonation.donor.data.remote

import com.blooddonation.donor.data.local.SessionStore
import com.blooddonation.donor.data.model.*
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import okhttp3.Authenticator
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Route
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.PUT
import android.util.Log
import java.io.IOException

/**
 * REST contract of the Spring Boot gateway (http://host:8081):
 *   POST /api/auth/register   -> 201 | 409 e-mail exists | 400/422 invalid
 *   POST /api/auth/login      -> 200 {token, refreshToken, role, fullName} | 401 bad credentials | 403 blocked
 *   POST /api/auth/refresh    -> 200 {token, refreshToken, ...} | 401 refresh token expired
 *   GET  /api/donor/profile   -> 200 ProfileDto | 404 not created yet
 *   PUT  /api/donor/profile   -> 200 ProfileDto | 400/422 invalid
 *   GET  /api/account         -> 200 AccountDto
 *   PUT  /api/account         -> 200 AccountDto | 400/422 invalid        (name + phone)
 *   PUT  /api/account/password-> 204 | 403 wrong current password | 400/422 weak password
 *   DELETE /api/account       -> 204
 *   GET  /api/donor/requests  -> 200 RequestsDto (open requests of verified hospitals, matched to this donor)
 *   GET  /api/donor/donations -> 200 [DonationDto] (donations confirmed by hospitals, newest first)
 */
interface DonApi {
    @POST("api/auth/register")
    suspend fun register(@Body body: RegisterRequest): Response<Unit>

    @POST("api/auth/login")
    suspend fun login(@Body body: LoginRequest): Response<LoginResponse>

    @POST("api/auth/refresh")
    suspend fun refresh(@Body body: RefreshRequest): Response<LoginResponse>

    @GET("api/donor/profile")
    suspend fun getProfile(): Response<ProfileDto>

    @PUT("api/donor/profile")
    suspend fun updateProfile(@Body body: ProfileDto): Response<ProfileDto>

    @GET("api/account")
    suspend fun getAccount(): Response<AccountDto>

    @PUT("api/account")
    suspend fun updateAccount(@Body body: UpdateAccountRequest): Response<AccountDto>

    @PUT("api/account/password")
    suspend fun changePassword(@Body body: ChangePasswordRequest): Response<Unit>

    @DELETE("api/account")
    suspend fun deleteAccount(): Response<Unit>

    @GET("api/donor/requests")
    suspend fun getRequests(): Response<RequestsDto>

    @GET("api/donor/donations")
    suspend fun getDonations(): Response<List<DonationDto>>

    @GET("api/donor/offers/pending")
    suspend fun getPendingOffers(): Response<List<OfferDto>>

    @POST("api/donor/offers/{id}/accept")
    suspend fun acceptOffer(@Path("id") id: Long): Response<Unit>

    @POST("api/donor/offers/{id}/decline")
    suspend fun declineOffer(@Path("id") id: Long): Response<Unit>

}

/**
 * Called by OkHttp when the server answers 401. Exchanges the refresh token for a new pair, saves it and
 * retries the request once. If the refresh token is no longer valid the session is cleared, which sends the donor
 * back to the login screen. Only one refresh runs at a time (synchronized): parallel 401s reuse the new token.
 */
class TokenAuthenticator(
    private val store: SessionStore,
    private val refreshApi: () -> DonApi,
) : Authenticator {
    override fun authenticate(route: Route?, response: okhttp3.Response): Request? {
        // Never loop: give up when this request was already a retry, or is the login / refresh call itself.
        if (response.priorResponse != null) return null
        val path = response.request.url.encodedPath
        if (path.endsWith("/api/auth/login") || path.endsWith("/api/auth/refresh")) return null

        synchronized(this) {
            val sent = response.request.header("Authorization")?.removePrefix("Bearer ")
            val current = runBlocking { store.token() }
            // Another request already refreshed while this one was waiting: just retry with the new token.
            if (current != null && current != sent) return response.request.withToken(current)

            val refresh = runBlocking { store.refreshToken() }
            if (refresh.isNullOrEmpty()) { runBlocking { store.clear() }; return null }

            val result = runBlocking { runCatching { refreshApi().refresh(RefreshRequest(refresh)) }.getOrNull() }
            val body = result?.body()
            return when {
                result != null && result.isSuccessful && body != null && !body.refreshToken.isNullOrEmpty() -> {
                    runBlocking { store.saveTokens(body.token, body.refreshToken) }
                    response.request.withToken(body.token)
                }
                // 401/403 from the server: the refresh token is expired or the account is blocked → log out.
                result != null && (result.code() == 401 || result.code() == 403) -> {
                    runBlocking { store.clear() }
                    null
                }
                // Network problem: keep the session, the request simply fails and can be retried later.
                else -> null
            }
        }
    }

    private fun Request.withToken(token: String) = newBuilder().header("Authorization", "Bearer $token").build()
}

/** Adds the JWT to every request once the user is logged in. */
class AuthInterceptor(private val store: SessionStore) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): okhttp3.Response {
        val token = runBlocking { store.token() }
        val request = if (token != null) {
            chain.request().newBuilder().header("Authorization", "Bearer $token").build()
        } else chain.request()
        return chain.proceed(request)
    }
}

internal suspend fun <T> apiCall(
    json: Json,
    unauthorized: DonError = DonError.SessionExpired,
    forbidden: DonError = DonError.SessionExpired,
    conflict: DonError = DonError.EmailAlreadyUsed,
    block: suspend () -> Response<T>,
): Result<T?> = try {
    val r = block()
    if (r.isSuccessful) Result.success(r.body()) else {
        val body = runCatching {
            json.decodeFromString<ErrorBody>(r.errorBody()?.string().orEmpty())
        }.getOrNull()
        // Prefer the first field error ("Invalid phone number") over the generic "Some fields are invalid."
        val msg = body?.fields?.values?.firstOrNull() ?: body?.message
        Result.failure(
            when (r.code()) {
                400, 422 -> DonError.Validation(msg)
                401 -> unauthorized
                403 -> forbidden
                404 -> DonError.NotFound
                409 -> conflict
                else -> DonError.Server(msg)
            }
        )
    }
} catch (e: IOException) {
    Log.e("DonApi", "Network error: ${e.javaClass.simpleName}: ${e.message}", e)
    Result.failure(DonError.Network)
} catch (e: SerializationException) {
    Result.failure(DonError.Server(null))
}
