package com.blooddonation.donor.data.remote

import com.blooddonation.donor.data.local.SessionStore
import com.blooddonation.donor.data.model.*
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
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
 * ASSUMED REST contract – adjust paths/fields to your backend:
 *   POST /api/auth/register   -> 201 | 409 e-mail exists | 400/422 invalid
 *   POST /api/auth/login      -> 200 {token, role, fullName} | 401 bad credentials | 403 blocked
 *   GET  /api/donor/profile   -> 200 ProfileDto | 404 not created yet
 *   PUT  /api/donor/profile   -> 200 ProfileDto | 400/422 invalid
 *   GET  /api/account         -> 200 AccountDto
 *   PUT  /api/account         -> 200 AccountDto | 400/422 invalid        (name + phone)
 *   PUT  /api/account/password-> 204 | 403 wrong current password | 400/422 weak password
 *   DELETE /api/account       -> 204
 *   GET  /api/donor/requests  -> 200 RequestsDto (open requests of verified hospitals, matched to this donor)
 */
interface DonApi {
    @POST("api/auth/register")
    suspend fun register(@Body body: RegisterRequest): Response<Unit>

    @POST("api/auth/login")
    suspend fun login(@Body body: LoginRequest): Response<LoginResponse>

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

    @GET("api/donor/offers/pending")
    suspend fun getPendingOffers(): Response<List<OfferDto>>

    @POST("api/donor/offers/{id}/accept")
    suspend fun acceptOffer(@Path("id") id: Long): Response<Unit>

    @POST("api/donor/offers/{id}/decline")
    suspend fun declineOffer(@Path("id") id: Long): Response<Unit>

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
