package com.blooddonation.donor.data.repository

import com.blooddonation.donor.R
import com.blooddonation.donor.data.model.*
import com.blooddonation.donor.data.remote.DonApi
import com.blooddonation.donor.data.remote.apiCall
import com.blooddonation.donor.util.AppStrings
import kotlinx.serialization.json.Json
import java.time.LocalDate

/** Blood requests the server sent to the logged-in donor (one donor at a time, closest first). */
interface OffersRepository {
    suspend fun pending(): Result<List<Offer>>
    suspend fun accept(id: Long): Result<Unit>
    suspend fun decline(id: Long): Result<Unit>
}

class RemoteOffersRepository(private val api: DonApi, private val json: Json) : OffersRepository {
    private val alreadyAnswered: DonError.Server
        get() = DonError.Server(AppStrings.get(R.string.g3_offer_already_answered))

    override suspend fun pending(): Result<List<Offer>> =
        apiCall(json) { api.getPendingOffers() }.map { list -> list.orEmpty().map { it.toDomain() } }

    override suspend fun accept(id: Long): Result<Unit> =
        apiCall(json, conflict = alreadyAnswered) { api.acceptOffer(id) }.map { }

    override suspend fun decline(id: Long): Result<Unit> =
        apiCall(json, conflict = alreadyAnswered) { api.declineOffer(id) }.map { }

    private fun OfferDto.toDomain() = Offer(
        id = id,
        hospitalName = hospitalName,
        hospitalAddress = hospitalAddress,
        hospitalPhone = hospitalPhone?.takeIf { it.isNotBlank() },
        bloodGroup = bloodGroup,
        unitsNeeded = unitsNeeded,
        urgency = urgency,
        neededBy = neededBy?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
        notes = notes?.takeIf { it.isNotBlank() },
        distanceKm = distanceKm,
    )
}

/** Offline demo (fakeBackend=true): no hospital is publishing, so nothing is ever sent to the donor. */
class FakeOffersRepository : OffersRepository {
    override suspend fun pending(): Result<List<Offer>> = Result.success(emptyList())
    override suspend fun accept(id: Long): Result<Unit> = Result.success(Unit)
    override suspend fun decline(id: Long): Result<Unit> = Result.success(Unit)
}