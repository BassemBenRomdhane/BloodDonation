package com.blooddonation.donor.util

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Rules for the donation log and the "next donation" date. */
object DonationRules {
    // The real waiting period depends on the blood donation centre, so the donor chooses it in the app.
    const val DEFAULT_WAITING_DAYS = 90
    val WAITING_OPTIONS = listOf(56, 84, 90, 120)

    fun nextEligibleDate(last: LocalDate?, waitingDays: Int): LocalDate? = last?.plusDays(waitingDays.toLong())

    fun daysUntil(date: LocalDate, today: LocalDate = LocalDate.now()): Long = ChronoUnit.DAYS.between(today, date)

    fun validateDonationDate(date: LocalDate?, existing: List<LocalDate>, today: LocalDate = LocalDate.now()): String? {
        if (date == null) return "Select the donation date"
        if (date.isAfter(today)) return "The date cannot be in the future"
        if (date in existing) return "A donation is already logged on this date"
        return null
    }
}

data class DonorBadge(val title: String, val description: String, val required: Int, val earned: Boolean)

/** Badges are earned from the number of logged donations. */
object Badges {
    private data class Def(val title: String, val description: String, val required: Int)

    private val DEFS = listOf(
        Def("First drop", "Log your first donation", 1),
        Def("Regular", "Log 3 donations", 3),
        Def("Committed", "Log 5 donations", 5),
        Def("Hero", "Log 10 donations", 10),
        Def("Legend", "Log 25 donations", 25),
    )

    fun forCount(count: Int): List<DonorBadge> =
        DEFS.map { DonorBadge(it.title, it.description, it.required, count >= it.required) }

    /** Donations still needed for the next badge, or null when all are earned. */
    fun nextTarget(count: Int): Int? = DEFS.firstOrNull { count < it.required }?.let { it.required - count }
}
