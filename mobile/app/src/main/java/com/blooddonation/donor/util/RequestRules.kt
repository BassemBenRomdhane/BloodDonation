package com.blooddonation.donor.util

import com.blooddonation.donor.R
import com.blooddonation.donor.data.model.BloodRequest
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.round
import kotlin.math.sin
import kotlin.math.sqrt

object Geo {
    /** Straight-line distance in km between two GPS points (haversine). */
    fun distanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2) * sin(dLon / 2)
        return 6371.0 * 2 * atan2(sqrt(a), sqrt(1 - a))
    }

    fun round1(km: Double): Double = round(km * 10.0) / 10.0
}

/** Pure rules of the "Requests" tab (no Android types, so they are unit tested on the JVM). */
object RequestRules {
    /** Radius choices offered next to "Any distance". */
    val RADII_KM = listOf(10, 30, 50)

    /**
     * Number of requests the donor can serve that were published after the last one they looked at.
     * Null [lastSeenId] means "first time on this phone": nothing is counted as new.
     */
    fun countNew(items: List<BloodRequest>, lastSeenId: Long?): Int =
        if (lastSeenId == null) 0 else items.count { it.compatible && it.id > lastSeenId }

    /** [onlyMine] hides the requests the donor's blood group cannot serve; [radiusKm] hides far or unlocated ones. */
    fun arrange(items: List<BloodRequest>, onlyMine: Boolean, radiusKm: Int?, nearestFirst: Boolean): List<BloodRequest> {
        val kept = items
            .filter { !onlyMine || it.compatible }
            .filter { radiusKm == null || (it.distanceKm != null && it.distanceKm <= radiusKm) }
        // Most urgent first (requests the donor can serve always come before the others)
        val byUrgency = compareByDescending<BloodRequest> { it.compatible }
            .thenByDescending { it.urgency.ordinal }
            .thenBy(nullsLast<Double>()) { it.distanceKm }
            .thenBy(nullsLast<Long>()) { it.neededBy?.toEpochDay() }
            .thenByDescending { it.id }
        // Nearest first (unknown distance last)
        val byDistance = compareBy<BloodRequest, Double?>(nullsLast<Double>()) { it.distanceKm }
            .thenByDescending { it.compatible }
            .thenByDescending { it.urgency.ordinal }
            .thenByDescending { it.id }
        return kept.sortedWith(if (nearestFirst) byDistance else byUrgency)
    }

    /** "850 m" is shown as "< 1 km"; 4.2 -> "4.2 km"; 37.6 -> "38 km". Null when the distance is unknown. */
    fun formatDistance(km: Double?): String? = when {
        km == null -> null
        km < 1.0 -> "< 1 km"
        km < 10.0 -> String.format(java.util.Locale.US, "%.1f km", km)
        else -> "${Math.round(km)} km"
    }

    private val DateFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", java.util.Locale.ENGLISH)

    /** "Today", "Tomorrow", "In 3 days", otherwise the date; "-" when unknown. */
    fun dueText(neededBy: LocalDate?, today: LocalDate = LocalDate.now()): String {
        if (neededBy == null) return "-"
        return when (val days = ChronoUnit.DAYS.between(today, neededBy)) {
            0L -> "Today"
            1L -> "Tomorrow"
            in 2L..6L -> "In $days days"
            else -> neededBy.format(DateFormat)
        }
    }

    // ---- translated versions used by the screens (the functions above keep English output for the unit tests) ----

    /** Like [formatDistance] but with the unit written in the language chosen in the app. */
    fun distanceLabel(km: Double?): String? = when {
        km == null -> null
        km < 1.0 -> AppStrings.get(R.string.g3_distance_less_than_1)
        km < 10.0 -> AppStrings.get(R.string.g3_distance_km, String.format(java.util.Locale.US, "%.1f", km))
        else -> AppStrings.get(R.string.g3_distance_km, Math.round(km).toString())
    }

    /** Like [dueText] but translated; dates follow the language chosen in the app. */
    fun dueLabel(neededBy: LocalDate?, today: LocalDate = LocalDate.now()): String {
        if (neededBy == null) return "-"
        return when (val days = ChronoUnit.DAYS.between(today, neededBy)) {
            0L -> AppStrings.get(R.string.g3_due_today)
            1L -> AppStrings.get(R.string.g3_due_tomorrow)
            2L -> AppStrings.get(R.string.g3_due_in_two_days)
            in 3L..6L -> AppStrings.get(R.string.g3_due_in_days, days.toInt())
            else -> neededBy.format(DateTimeFormatter.ofPattern("d MMM yyyy", java.util.Locale.getDefault()))
        }
    }

    fun plural(n: Int, word: String): String = if (n == 1) "$n $word" else "$n ${word}s"
}
