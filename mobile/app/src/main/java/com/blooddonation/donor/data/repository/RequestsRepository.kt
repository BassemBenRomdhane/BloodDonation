package com.blooddonation.donor.data.repository

import com.blooddonation.donor.data.model.*
import com.blooddonation.donor.data.remote.DonApi
import com.blooddonation.donor.data.remote.apiCall
import com.blooddonation.donor.util.Compatibility
import com.blooddonation.donor.util.Geo
import kotlinx.coroutines.delay
import kotlinx.serialization.json.Json
import java.time.LocalDate

/** Open blood requests of verified hospitals, matched to the logged-in donor. */
interface RequestsRepository {
    suspend fun list(): Result<RequestsResult>
}

class RemoteRequestsRepository(private val api: DonApi, private val json: Json) : RequestsRepository {

    override suspend fun list(): Result<RequestsResult> =
        apiCall(json) { api.getRequests() }.map { dto ->
            RequestsResult(
                donorBloodGroup = dto?.donorBloodGroup,
                locationKnown = dto?.locationKnown ?: false,
                items = dto?.requests.orEmpty().map { it.toDomain() },
            )
        }

    private fun BloodRequestDto.toDomain() = BloodRequest(
        id = id,
        hospitalName = hospitalName,
        hospitalAddress = hospitalAddress,
        hospitalPhone = hospitalPhone?.takeIf { it.isNotBlank() },
        hospitalLatitude = hospitalLatitude,
        hospitalLongitude = hospitalLongitude,
        bloodGroup = bloodGroup,
        unitsNeeded = unitsNeeded,
        urgency = urgency,
        neededBy = neededBy?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
        notes = notes?.takeIf { it.isNotBlank() },
        distanceKm = distanceKm,
        compatible = compatible,
    )
}

/**
 * Offline demo (fakeBackend=true): a few sample requests around Tunisia, matched to the demo donor's profile.
 * Every refresh "publishes" one more request (up to the end of the list) so the "new requests" badge can be tried.
 */
class FakeRequestsRepository(private val donors: DonorRepository) : RequestsRepository {
    private class Sample(
        val id: Long, val hospital: String, val address: String, val phone: String,
        val lat: Double, val lng: Double, val group: BloodGroup, val units: Int,
        val urgency: Urgency, val inDays: Long, val notes: String?,
    )

    private val samples = listOf(
        Sample(1, "Hôpital Charles Nicolle", "Boulevard 9 Avril, Tunis", "71578000", 36.8028, 10.1658, BloodGroup.O_NEG, 5, Urgency.CRITICAL, 1, "Emergency surgery, any O- donor please."),
        Sample(2, "Hôpital Habib Bourguiba", "Route El Ain, Sfax", "74241511", 34.7392, 10.7600, BloodGroup.A_POS, 3, Urgency.URGENT, 3, "Planned operation on Monday."),
        Sample(3, "Hôpital Sahloul", "Route de Ceinture, Sousse", "73369000", 35.8300, 10.5900, BloodGroup.B_POS, 2, Urgency.NORMAL, 10, null),
        Sample(4, "Hôpital La Rabta", "Jebbari, Tunis", "71578155", 36.8137, 10.1450, BloodGroup.AB_NEG, 1, Urgency.NORMAL, 6, null),
        Sample(5, "Hôpital Fattouma Bourguiba", "Avenue Farhat Hached, Monastir", "73460000", 35.7700, 10.8200, BloodGroup.A_NEG, 2, Urgency.URGENT, 2, "Newborn unit."),
        Sample(6, "Hôpital Mongi Slim", "La Marsa, Tunis", "71744000", 36.8780, 10.3250, BloodGroup.O_POS, 4, Urgency.URGENT, 4, null),
        Sample(7, "Hôpital Farhat Hached", "Sousse", "73102000", 35.8200, 10.6100, BloodGroup.B_NEG, 2, Urgency.CRITICAL, 1, "Accident victims."),
        Sample(8, "Hôpital Ibn Jazzar", "Kairouan", "77232000", 35.6800, 10.0900, BloodGroup.O_POS, 3, Urgency.NORMAL, 8, null),
    )
    private var visible = 5

    override suspend fun list(): Result<RequestsResult> {
        delay(500)
        val profile = donors.getProfile().getOrNull() ?: DonorProfile()
        val group = profile.bloodGroup
        val place = profile.governorate
        val today = LocalDate.now()
        val items = samples.take(visible).map { s ->
            BloodRequest(
                id = s.id, hospitalName = s.hospital, hospitalAddress = s.address, hospitalPhone = s.phone,
                hospitalLatitude = s.lat, hospitalLongitude = s.lng, bloodGroup = s.group,
                unitsNeeded = s.units, urgency = s.urgency, neededBy = today.plusDays(s.inDays), notes = s.notes,
                distanceKm = place?.let { Geo.round1(Geo.distanceKm(it.latitude, it.longitude, s.lat, s.lng)) },
                compatible = group == null || Compatibility.canGive(group, s.group),
            )
        }
        if (visible < samples.size) visible++
        return Result.success(RequestsResult(group, place != null, items))
    }
}
