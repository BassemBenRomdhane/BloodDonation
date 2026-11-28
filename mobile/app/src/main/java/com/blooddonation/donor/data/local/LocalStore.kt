package com.blooddonation.donor.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.blooddonation.donor.util.AppLanguage
import com.blooddonation.donor.util.DonationRules
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.localDataStore by preferencesDataStore(name = "local_data")

/** One donation written by the donor in the log. [date] is ISO yyyy-MM-dd. */
@Serializable
data class Donation(val id: Long, val date: String, val place: String = "", val note: String = "")

/** Copy of the emergency card details, kept so the card still opens without a connection. */
@Serializable
data class CardInfo(val name: String, val bloodGroup: String? = null, val phone: String = "")

/**
 * Data that lives only on the phone: donation log, reminder settings, card copy, app lock.
 * Per-account values are keyed by the account e-mail, so two donors sharing a phone do not mix their data.
 */
class LocalStore(context: Context) {
    private val ds = context.localDataStore
    private val json = Json { ignoreUnknownKeys = true }

    private fun donationsKey(email: String) = stringPreferencesKey("donations_${email.lowercase()}")
    private fun waitingKey(email: String) = intPreferencesKey("waiting_${email.lowercase()}")
    private fun reminderKey(email: String) = booleanPreferencesKey("reminder_${email.lowercase()}")
    private fun cardKey(email: String) = stringPreferencesKey("card_${email.lowercase()}")
    private fun seenRequestKey(email: String) = longPreferencesKey("seen_request_${email.lowercase()}")
    private fun lastDonationKey(email: String) = stringPreferencesKey("last_donation_${email.lowercase()}")
    private val lockKey = booleanPreferencesKey("app_lock")
    private val languageKey = stringPreferencesKey("app_language")

    private fun decode(raw: String?): List<Donation> =
        raw?.let { runCatching { json.decodeFromString<List<Donation>>(it) }.getOrNull() }.orEmpty()

    // ---- donation log ----

    /** Newest first. */
    fun donations(email: String): Flow<List<Donation>> = ds.data.map { p ->
        decode(p[donationsKey(email)])
            .sortedWith(compareByDescending<Donation> { it.date }.thenByDescending { it.id })
    }

    suspend fun addDonation(email: String, donation: Donation) {
        ds.edit { p ->
            val key = donationsKey(email)
            p[key] = json.encodeToString(decode(p[key]) + donation)
        }
    }

    suspend fun deleteDonation(email: String, id: Long) {
        ds.edit { p ->
            val key = donationsKey(email)
            p[key] = json.encodeToString(decode(p[key]).filterNot { it.id == id })
        }
    }

    // ---- last donation confirmed by a hospital (copy of the server value, used by the reminder and offline) ----

    fun lastDonation(email: String): Flow<String?> = ds.data.map { it[lastDonationKey(email)] }

    suspend fun setLastDonation(email: String, isoDate: String?) {
        ds.edit { if (isoDate == null) it.remove(lastDonationKey(email)) else it[lastDonationKey(email)] = isoDate }
    }

    // ---- reminder settings ----

    fun waitingDays(email: String): Flow<Int> =
        ds.data.map { it[waitingKey(email)] ?: DonationRules.DEFAULT_WAITING_DAYS }

    suspend fun setWaitingDays(email: String, days: Int) {
        ds.edit { it[waitingKey(email)] = days }
    }

    fun reminderEnabled(email: String): Flow<Boolean> = ds.data.map { it[reminderKey(email)] ?: false }

    suspend fun setReminderEnabled(email: String, enabled: Boolean) {
        ds.edit { it[reminderKey(email)] = enabled }
    }

    // ---- emergency card copy ----

    fun card(email: String): Flow<CardInfo?> = ds.data.map { p ->
        p[cardKey(email)]?.let { runCatching { json.decodeFromString<CardInfo>(it) }.getOrNull() }
    }

    suspend fun saveCard(email: String, info: CardInfo) {
        ds.edit { it[cardKey(email)] = json.encodeToString(info) }
    }

    // ---- blood requests already seen ----

    /** Highest request id the donor has already looked at; null until the first load on this phone. */
    fun lastSeenRequestId(email: String): Flow<Long?> = ds.data.map { it[seenRequestKey(email)] }

    suspend fun setLastSeenRequestId(email: String, id: Long) {
        ds.edit { it[seenRequestKey(email)] = id }
    }

    // ---- app lock (per phone, not per account) ----

    val lockEnabled: Flow<Boolean> = ds.data.map { it[lockKey] ?: false }

    suspend fun setLockEnabled(enabled: Boolean) {
        ds.edit { it[lockKey] = enabled }
    }

    // ---- interface language (per phone) ----

    val language: Flow<AppLanguage> = ds.data.map { AppLanguage.fromCode(it[languageKey]) }

    suspend fun setLanguage(language: AppLanguage) {
        ds.edit { it[languageKey] = language.code }
    }

    /** Removes everything stored for an account (used when the account is deleted). */
    suspend fun clearUser(email: String) {
        ds.edit { p ->
            p.remove(donationsKey(email))
            p.remove(waitingKey(email))
            p.remove(reminderKey(email))
            p.remove(cardKey(email))
            p.remove(seenRequestKey(email))
            p.remove(lastDonationKey(email))
        }
    }
}
