package com.blooddonation.donor.data.repository

import com.blooddonation.donor.data.local.SessionStore
import com.blooddonation.donor.data.model.Role

/**
 * In-memory "database" for the offline demo (fakeBackend=true). Data resets when the app process dies.
 * Hospital and admin accounts exist only to show that this app refuses them: they use the web site.
 */
class FakeDatabase(val store: SessionStore) {

    data class Acc(
        val id: Long,
        val name: String,
        val email: String,
        val password: String,
        val role: Role,
        val blocked: Boolean,
        val phone: String,
        val consentDate: String?,
    )

    val accounts = mutableListOf(
        Acc(1, "Admin Principal", "admin@don.tn", "Admin123", Role.ADMIN, false, "23123456", "2026-10-01"),
        Acc(2, "Sarra Ben Ali", "donor@don.tn", "Donor123", Role.DONOR, false, "20123456", "2026-10-01"),
        Acc(3, "Karim Trabelsi", "hospital@don.tn", "Hospital123", Role.HOSPITAL_STAFF, false, "22123456", "2026-10-01"),
        Acc(5, "Yassine Gharbi", "blocked@don.tn", "Donor123", Role.DONOR, true, "21123456", "2026-10-01"),
        Acc(6, "Ines Mansour", "ines@don.tn", "Donor123", Role.DONOR, false, "21223456", "2026-10-01"),
    )

    var nextUserId = 100L

    suspend fun currentEmail(): String? = store.token()?.removePrefix(FAKE_TOKEN_PREFIX)
}
