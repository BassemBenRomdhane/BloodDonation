package com.blooddonation.donor.util

import com.blooddonation.donor.data.model.DonationRecord
import java.time.LocalDate

/** Small helpers on the list of donations confirmed by hospitals. */
object DonationHistory {
    fun newestFirst(items: List<DonationRecord>): List<DonationRecord> =
        items.sortedWith(compareByDescending<DonationRecord> { it.date }.thenByDescending { it.id })

    fun latestDate(items: List<DonationRecord>): LocalDate? = items.maxOfOrNull { it.date }

    /** Eligible again today when the waiting period is over (or when nothing was ever donated). */
    fun isEligible(last: LocalDate?, waitingDays: Int, today: LocalDate = LocalDate.now()): Boolean {
        val next = DonationRules.nextEligibleDate(last, waitingDays) ?: return true
        return !next.isAfter(today)
    }
}
