package com.blooddonation.donor.data.repository

import com.blooddonation.donor.data.local.SessionStore
import com.blooddonation.donor.data.model.*
import com.blooddonation.donor.data.remote.DonApi
import com.blooddonation.donor.data.remote.apiCall
import kotlinx.coroutines.delay
import kotlinx.serialization.json.Json
import java.time.LocalDate

interface DonorRepository {
    suspend fun getProfile(): Result<DonorProfile>
    suspend fun updateProfile(profile: DonorProfile): Result<DonorProfile>
}

class RemoteDonorRepository(private val api: DonApi, private val json: Json) : DonorRepository {

    override suspend fun getProfile(): Result<DonorProfile> {
        val res = apiCall(json) { api.getProfile() }
        if (res.exceptionOrNull() === DonError.NotFound) return Result.success(DonorProfile())
        return res.map { it?.toDomain() ?: DonorProfile() }
    }

    override suspend fun updateProfile(profile: DonorProfile): Result<DonorProfile> =
        apiCall(json) { api.updateProfile(profile.toDto()) }.map { it?.toDomain() ?: profile }

    private fun ProfileDto.toDomain(): DonorProfile {
        val lat = latitude
        val lng = longitude
        return DonorProfile(
            bloodGroup = bloodGroup,
            birthDate = birthDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
            gender = gender,
            governorate = if (lat != null && lng != null) Governorates.nearest(lat, lng).copy(latitude = lat, longitude = lng) else null,
            available = available,
        )
    }

    private fun DonorProfile.toDto() = ProfileDto(
        bloodGroup = bloodGroup,
        birthDate = birthDate?.toString(),
        gender = gender,
        latitude = governorate?.latitude,
        longitude = governorate?.longitude,
        available = available,
    )
}

/** Offline demo: keeps one profile per demo account (keyed by the e-mail inside the fake token). */
class FakeDonorRepository(private val store: SessionStore) : DonorRepository {
    private val profiles = mutableMapOf<String, DonorProfile>()

    private suspend fun key() = store.token()?.removePrefix(FAKE_TOKEN_PREFIX).orEmpty()

    override suspend fun getProfile(): Result<DonorProfile> {
        delay(400)
        return Result.success(profiles[key()] ?: DonorProfile())
    }

    override suspend fun updateProfile(profile: DonorProfile): Result<DonorProfile> {
        delay(400)
        profiles[key()] = profile
        return Result.success(profile)
    }

    fun remove(email: String) {
        profiles.remove(email)
    }
}
