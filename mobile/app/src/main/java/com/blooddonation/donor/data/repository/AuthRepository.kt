package com.blooddonation.donor.data.repository

import com.blooddonation.donor.util.AppStrings
import com.blooddonation.donor.R
import com.blooddonation.donor.data.local.SessionStore
import com.blooddonation.donor.data.model.*
import com.blooddonation.donor.data.remote.DonApi
import com.blooddonation.donor.data.remote.apiCall
import kotlinx.coroutines.delay
import kotlinx.serialization.json.Json
import java.time.LocalDate

interface AuthRepository {
    suspend fun register(fullName: String, email: String, phone: String, password: String, consent: Boolean): Result<Unit>

    /** On success the session is persisted. Only donor accounts may use this app. */
    suspend fun login(email: String, password: String): Result<Session>

    suspend fun logout()
}

class RemoteAuthRepository(
    private val api: DonApi,
    private val store: SessionStore,
    private val json: Json,
) : AuthRepository {

    override suspend fun register(
        fullName: String, email: String, phone: String, password: String, consent: Boolean,
    ): Result<Unit> =
        apiCall(json) { api.register(RegisterRequest(fullName.trim(), email.trim(), phone.trim(), password, consent)) }
            .map { }

    override suspend fun login(email: String, password: String): Result<Session> {
        val res = apiCall(json, unauthorized = DonError.InvalidCredentials, forbidden = DonError.AccountBlocked) {
            api.login(LoginRequest(email.trim(), password))
        }
        val body = res.getOrElse { return Result.failure(it) } ?: return Result.failure(DonError.Server(null))
        if (body.role != Role.DONOR) return Result.failure(DonError.NotADonor)
        val session = Session(body.token, body.role, body.fullName, email.trim().lowercase(), body.refreshToken.orEmpty())
        store.save(session)
        return Result.success(session)
    }

    override suspend fun logout() = store.clear()
}

/** Token prefix used by the offline demo backend (the e-mail is part of the fake token). */
const val FAKE_TOKEN_PREFIX = "fake-jwt-"

/** Offline demo backend for authentication and account settings. */
class FakeAuthRepository(
    private val db: FakeDatabase,
    private val onAccountDeleted: (email: String) -> Unit = {},
) : AuthRepository, AccountRepository {

    // ---- AuthRepository ----

    override suspend fun register(
        fullName: String, email: String, phone: String, password: String, consent: Boolean,
    ): Result<Unit> {
        delay(500)
        if (!consent) return Result.failure(DonError.Validation(AppStrings.get(R.string.g4_err_consent_required)))
        if (db.accounts.any { it.email.equals(email.trim(), ignoreCase = true) }) {
            return Result.failure(DonError.EmailAlreadyUsed)
        }
        db.accounts.add(
            FakeDatabase.Acc(
                db.nextUserId++, fullName.trim(), email.trim(), password, Role.DONOR, false,
                phone.trim(), LocalDate.now().toString(),
            )
        )
        return Result.success(Unit)
    }

    override suspend fun login(email: String, password: String): Result<Session> {
        delay(500)
        val acc = db.accounts.firstOrNull { it.email.equals(email.trim(), ignoreCase = true) && it.password == password }
            ?: return Result.failure(DonError.InvalidCredentials)
        if (acc.blocked) return Result.failure(DonError.AccountBlocked)
        if (acc.role != Role.DONOR) return Result.failure(DonError.NotADonor)
        val session = Session(FAKE_TOKEN_PREFIX + acc.email, acc.role, acc.name, acc.email.lowercase())
        db.store.save(session)
        return Result.success(session)
    }

    override suspend fun logout() = db.store.clear()

    // ---- AccountRepository ----

    private suspend fun currentIndex(): Int {
        val email = db.currentEmail()
        return db.accounts.indexOfFirst { it.email == email }
    }

    private fun FakeDatabase.Acc.toAccount() = Account(name, email, phone, consentGiven = true, consentDate = consentDate)

    override suspend fun getAccount(): Result<Account> {
        delay(300)
        val i = currentIndex()
        if (i < 0) return Result.failure(DonError.SessionExpired)
        return Result.success(db.accounts[i].toAccount())
    }

    override suspend fun updateAccount(fullName: String, phone: String): Result<Account> {
        delay(400)
        val i = currentIndex()
        if (i < 0) return Result.failure(DonError.SessionExpired)
        db.accounts[i] = db.accounts[i].copy(name = fullName.trim(), phone = phone.trim())
        db.store.updateName(fullName.trim())
        return Result.success(db.accounts[i].toAccount())
    }

    override suspend fun changePassword(current: String, new: String): Result<Unit> {
        delay(400)
        val i = currentIndex()
        if (i < 0) return Result.failure(DonError.SessionExpired)
        if (db.accounts[i].password != current) return Result.failure(DonError.WrongPassword)
        db.accounts[i] = db.accounts[i].copy(password = new)
        return Result.success(Unit)
    }

    override suspend fun deleteAccount(): Result<Unit> {
        delay(400)
        val i = currentIndex()
        if (i < 0) return Result.failure(DonError.SessionExpired)
        val email = db.accounts[i].email
        db.accounts.removeAt(i)
        onAccountDeleted(email)
        db.store.clear()
        return Result.success(Unit)
    }
}
