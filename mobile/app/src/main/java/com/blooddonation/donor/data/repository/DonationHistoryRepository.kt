package com.blooddonation.donor.data.repository

import com.blooddonation.donor.data.model.*
import com.blooddonation.donor.data.remote.DonApi
import com.blooddonation.donor.data.remote.apiCall
import com.blooddonation.donor.util.DonationHistory
import kotlinx.coroutines.delay
import kotlinx.serialization.json.Json
import java.time.LocalDate

/** Donations confirmed by hospitals for the logged-in donor (read-only: only a hospital can confirm one). */
interface DonationHistoryRepository {
    suspend fun list(): Result<List<DonationRecord>>
}

class RemoteDonationHistoryRepository(private val api: DonApi, private val json: Json) : DonationHistoryRepository {

    override suspend fun list(): Result<List<DonationRecord>> =
        apiCall(json) { api.getDonations() }.map { dtos ->
            DonationHistory.newestFirst(dtos.orEmpty().mapNotNull { it.toDomain() })
        }

    private fun DonationDto.toDomain(): DonationRecord? {
        val day = runCatching { LocalDate.parse(donationDate) }.getOrNull() ?: return null
        return DonationRecord(id, hospitalName, hospitalAddress, bloodGroup, day)
    }
}

/** Offline demo (fakeBackend=true): a few donations in the past. */
class FakeDonationHistoryRepository : DonationHistoryRepository {
    override suspend fun list(): Result<List<DonationRecord>> {
        delay(400)
        val today = LocalDate.now()
        return Result.success(
            listOf(
                DonationRecord(3, "Hôpital Charles Nicolle", "Boulevard 9 Avril, Tunis", BloodGroup.O_POS, today.minusDays(20)),
                DonationRecord(2, "Hôpital Sahloul", "Route de Ceinture, Sousse", BloodGroup.O_POS, today.minusDays(150)),
                DonationRecord(1, "Hôpital La Rabta", "Jebbari, Tunis", BloodGroup.O_POS, today.minusDays(300)),
            ),
        )
    }
}
