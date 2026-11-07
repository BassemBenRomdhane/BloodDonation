package com.blooddonation.donor.data.repository

import com.blooddonation.donor.data.local.SessionStore
import com.blooddonation.donor.data.model.*
import com.blooddonation.donor.data.remote.DonApi
import com.blooddonation.donor.data.remote.apiCall
import kotlinx.serialization.json.Json

/** Account-level actions of the logged-in donor (Settings screen). */
interface AccountRepository {
    suspend fun getAccount(): Result<Account>
    suspend fun updateAccount(fullName: String, phone: String): Result<Account>
    suspend fun changePassword(current: String, new: String): Result<Unit>

    /** On success the session is cleared, which sends the donor back to the login screen. */
    suspend fun deleteAccount(): Result<Unit>
}

class RemoteAccountRepository(
    private val api: DonApi,
    private val store: SessionStore,
    private val json: Json,
) : AccountRepository {

    override suspend fun getAccount(): Result<Account> =
        apiCall(json) { api.getAccount() }
            .mapCatching { dto -> dto?.toDomain() ?: throw DonError.Server(null) }

    override suspend fun updateAccount(fullName: String, phone: String): Result<Account> {
        val res = apiCall(json) { api.updateAccount(UpdateAccountRequest(fullName.trim(), phone.trim())) }
        res.exceptionOrNull()?.let { return Result.failure(it) }
        store.updateName(fullName.trim())
        return getAccount()
    }

    override suspend fun changePassword(current: String, new: String): Result<Unit> =
        apiCall(json, forbidden = DonError.WrongPassword) {
            api.changePassword(ChangePasswordRequest(current, new))
        }.map { }

    override suspend fun deleteAccount(): Result<Unit> {
        val res = apiCall(json) { api.deleteAccount() }
        res.exceptionOrNull()?.let { return Result.failure(it) }
        store.clear()
        return Result.success(Unit)
    }

    private fun AccountDto.toDomain() = Account(fullName, email, phone.orEmpty(), consentGiven, consentDate)
}
