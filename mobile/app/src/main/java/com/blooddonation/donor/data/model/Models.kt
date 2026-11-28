package com.blooddonation.donor.data.model

import androidx.annotation.StringRes
import com.blooddonation.donor.R
import com.blooddonation.donor.util.AppStrings
import kotlinx.serialization.Serializable
import java.time.LocalDate

// ---- Enums (names match the domain model / backend) ----

@Serializable
enum class Role { DONOR, HOSPITAL_STAFF, ADMIN }

@Serializable
enum class BloodGroup(val label: String) {
    A_POS("A+"), A_NEG("A-"), B_POS("B+"), B_NEG("B-"),
    AB_POS("AB+"), AB_NEG("AB-"), O_POS("O+"), O_NEG("O-")
}

@Serializable
enum class Gender(@StringRes private val res: Int) {
    MALE(R.string.g4_gender_male), FEMALE(R.string.g4_gender_female);

    /** Translated in the language chosen in the app. */
    val label: String get() = AppStrings.get(res)
}

// ---- Domain ----

data class Session(
    val token: String,
    val role: Role,
    val fullName: String,
    val email: String,
    /** Long-lived token used to get a new [token] when it expires (empty with the offline demo backend). */
    val refreshToken: String = "",
)

data class DonorProfile(
    val bloodGroup: BloodGroup? = null,
    val birthDate: LocalDate? = null,
    val gender: Gender? = null,
    val governorate: Governorate? = null,
    val available: Boolean = true,
)

/** The prototype lets the donor pick a governorate; the backend stores latitude/longitude. */
data class Governorate(val id: String, val latitude: Double, val longitude: Double) {
    /** Display name in the language chosen in the app (the id is the English/Latin name). */
    val name: String get() = AppStrings.get(Governorates.nameRes(id))
}

object Governorates {
    val all = listOf(
        Governorate("Ariana", 36.8665, 10.1647),
        Governorate("Béja", 36.7256, 9.1817),
        Governorate("Ben Arous", 36.7533, 10.2189),
        Governorate("Bizerte", 37.2744, 9.8739),
        Governorate("Gabès", 33.8815, 10.0982),
        Governorate("Gafsa", 34.4250, 8.7842),
        Governorate("Jendouba", 36.5011, 8.7802),
        Governorate("Kairouan", 35.6781, 10.0963),
        Governorate("Kasserine", 35.1676, 8.8365),
        Governorate("Kébili", 33.7044, 8.9690),
        Governorate("Le Kef", 36.1826, 8.7148),
        Governorate("Mahdia", 35.5047, 11.0622),
        Governorate("La Manouba", 36.8101, 10.0863),
        Governorate("Médenine", 33.3549, 10.5055),
        Governorate("Monastir", 35.7643, 10.8113),
        Governorate("Nabeul", 36.4561, 10.7376),
        Governorate("Sfax", 34.7406, 10.7603),
        Governorate("Sidi Bouzid", 35.0382, 9.4849),
        Governorate("Siliana", 36.0850, 9.3708),
        Governorate("Sousse", 35.8256, 10.6369),
        Governorate("Tataouine", 32.9297, 10.4518),
        Governorate("Tozeur", 33.9197, 8.1335),
        Governorate("Tunis", 36.8065, 10.1815),
        Governorate("Zaghouan", 36.4029, 10.1429),
    )

    fun nameRes(id: String): Int = when (id) {
        "Ariana" -> R.string.g4_gov_ariana
        "Béja" -> R.string.g4_gov_beja
        "Ben Arous" -> R.string.g4_gov_ben_arous
        "Bizerte" -> R.string.g4_gov_bizerte
        "Gabès" -> R.string.g4_gov_gabes
        "Gafsa" -> R.string.g4_gov_gafsa
        "Jendouba" -> R.string.g4_gov_jendouba
        "Kairouan" -> R.string.g4_gov_kairouan
        "Kasserine" -> R.string.g4_gov_kasserine
        "Kébili" -> R.string.g4_gov_kebili
        "Le Kef" -> R.string.g4_gov_kef
        "Mahdia" -> R.string.g4_gov_mahdia
        "La Manouba" -> R.string.g4_gov_manouba
        "Médenine" -> R.string.g4_gov_medenine
        "Monastir" -> R.string.g4_gov_monastir
        "Nabeul" -> R.string.g4_gov_nabeul
        "Sfax" -> R.string.g4_gov_sfax
        "Sidi Bouzid" -> R.string.g4_gov_sidi_bouzid
        "Siliana" -> R.string.g4_gov_siliana
        "Sousse" -> R.string.g4_gov_sousse
        "Tataouine" -> R.string.g4_gov_tataouine
        "Tozeur" -> R.string.g4_gov_tozeur
        "Tunis" -> R.string.g4_gov_tunis
        "Zaghouan" -> R.string.g4_gov_zaghouan
        else -> R.string.g4_err_generic
    }

    fun nearest(lat: Double, lng: Double): Governorate =
        all.minBy { (it.latitude - lat) * (it.latitude - lat) + (it.longitude - lng) * (it.longitude - lng) }
}

data class Account(
    val fullName: String,
    val email: String,
    val phone: String,
    val consentGiven: Boolean,
    val consentDate: String?,
)

// ---- Blood requests published by hospitals ----

@Serializable
enum class Urgency(@StringRes private val res: Int) {
    NORMAL(R.string.g4_urgency_normal), URGENT(R.string.g4_urgency_urgent), CRITICAL(R.string.g4_urgency_critical);

    val label: String get() = AppStrings.get(res)
}

/** One open request of a verified hospital, already matched to this donor by the server. */
data class BloodRequest(
    val id: Long,
    val hospitalName: String,
    val hospitalAddress: String,
    val hospitalPhone: String?,
    val hospitalLatitude: Double,
    val hospitalLongitude: Double,
    val bloodGroup: BloodGroup,
    val unitsNeeded: Int,
    val urgency: Urgency,
    val neededBy: LocalDate?,
    val notes: String?,
    /** Straight-line distance from the location saved in the donor's profile; null if none is saved. */
    val distanceKm: Double?,
    /** True when the donor's blood group can serve this request (always true while no group is saved). */
    val compatible: Boolean,
)

/** A request the server sent to this donor alone: accept it or decline it (then the next donor is asked). */
data class Offer(
    val id: Long,
    val hospitalName: String,
    val hospitalAddress: String,
    val hospitalPhone: String?,
    val bloodGroup: BloodGroup,
    val unitsNeeded: Int,
    val urgency: Urgency,
    val neededBy: LocalDate?,
    val notes: String?,
    val distanceKm: Double?,
)

/** A donation confirmed by a hospital: it is part of the donor's history. */
data class DonationRecord(
    val id: Long,
    val hospitalName: String,
    val hospitalAddress: String,
    val bloodGroup: BloodGroup,
    val date: LocalDate,
)

/** What the server returned: the requests plus what it matched them on. */
data class RequestsResult(
    val donorBloodGroup: BloodGroup?,
    val locationKnown: Boolean,
    val items: List<BloodRequest>,
)

// ---- Errors surfaced to the UI ----

sealed class DonError(message: String? = null) : Exception(message) {
    data object EmailAlreadyUsed : DonError()      // US01 5a
    data object InvalidCredentials : DonError()    // US02 2a
    data object AccountBlocked : DonError()        // US02 3a
    data object NotADonor : DonError()             // this app is donor-only (hospital/admin use the web site)
    data object SessionExpired : DonError()
    data object NotFound : DonError()
    data object WrongPassword : DonError()
    data object Network : DonError()
    class Validation(message: String?) : DonError(message)
    class Server(message: String?) : DonError(message)
}

// ---- Network DTOs ----

@Serializable
data class RegisterRequest(
    val fullName: String,
    val email: String,
    val phone: String,
    val password: String,
    val consentGiven: Boolean,
    val role: Role = Role.DONOR,
)

@Serializable
data class LoginRequest(val email: String, val password: String)

@Serializable
data class LoginResponse(val token: String, val refreshToken: String? = null, val role: Role, val fullName: String)

@Serializable
data class RefreshRequest(val refreshToken: String)

@Serializable
data class ProfileDto(
    val bloodGroup: BloodGroup? = null,
    val birthDate: String? = null, // ISO yyyy-MM-dd
    val gender: Gender? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val available: Boolean = true,
)

@Serializable
data class ErrorBody(val message: String? = null, val fields: Map<String, String>? = null)

@Serializable
data class AccountDto(
    val fullName: String,
    val email: String,
    val phone: String? = null,
    val consentGiven: Boolean = true,
    val consentDate: String? = null,
)

@Serializable
data class UpdateAccountRequest(val fullName: String, val phone: String)

@Serializable
data class ChangePasswordRequest(val currentPassword: String, val newPassword: String)

@Serializable
data class BloodRequestDto(
    val id: Long,
    val hospitalName: String,
    val hospitalAddress: String = "",
    val hospitalPhone: String? = null,
    val hospitalLatitude: Double = 0.0,
    val hospitalLongitude: Double = 0.0,
    val bloodGroup: BloodGroup,
    val unitsNeeded: Int = 1,
    val urgency: Urgency = Urgency.NORMAL,
    val neededBy: String? = null, // ISO yyyy-MM-dd
    val notes: String? = null,
    val distanceKm: Double? = null,
    val compatible: Boolean = true,
)

@Serializable
data class RequestsDto(
    val donorBloodGroup: BloodGroup? = null,
    val locationKnown: Boolean = false,
    val requests: List<BloodRequestDto> = emptyList(),
)


@Serializable
data class OfferDto(
    val id: Long,
    val hospitalName: String,
    val hospitalAddress: String = "",
    val hospitalPhone: String? = null,
    val bloodGroup: BloodGroup,
    val unitsNeeded: Int = 1,
    val urgency: Urgency = Urgency.NORMAL,
    val neededBy: String? = null, // ISO yyyy-MM-dd
    val notes: String? = null,
    val distanceKm: Double? = null,
)

@Serializable
data class DonationDto(
    val id: Long,
    val requestId: Long = 0,
    val hospitalName: String,
    val hospitalAddress: String = "",
    val bloodGroup: BloodGroup,
    val donationDate: String, // ISO yyyy-MM-dd
)
