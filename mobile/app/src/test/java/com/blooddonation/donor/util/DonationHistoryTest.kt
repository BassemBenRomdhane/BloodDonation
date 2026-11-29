package com.blooddonation.donor.util

import com.blooddonation.donor.data.model.BloodGroup
import com.blooddonation.donor.data.model.DonationRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class DonationHistoryTest {
    private val today = LocalDate.of(2026, 11, 21)

    private fun record(id: Long, date: LocalDate) = DonationRecord(id, "Hospital $id", "", BloodGroup.O_POS, date)

    @Test fun newestDonationComesFirst() {
        val sorted = DonationHistory.newestFirst(listOf(record(1, today.minusDays(100)), record(2, today.minusDays(5))))
        assertEquals(listOf(2L, 1L), sorted.map { it.id })
    }

    @Test fun sameDayIsSortedByNewestId() {
        val sorted = DonationHistory.newestFirst(listOf(record(1, today), record(2, today)))
        assertEquals(listOf(2L, 1L), sorted.map { it.id })
    }

    @Test fun latestDateIsTheMostRecentOne() =
        assertEquals(today.minusDays(5), DonationHistory.latestDate(listOf(record(1, today.minusDays(100)), record(2, today.minusDays(5)))))

    @Test fun emptyHistoryHasNoLatestDate() = assertNull(DonationHistory.latestDate(emptyList()))

    @Test fun neverDonatedMeansEligible() = assertTrue(DonationHistory.isEligible(null, 90, today))

    @Test fun notEligibleDuringTheWaitingPeriod() = assertFalse(DonationHistory.isEligible(today.minusDays(30), 90, today))

    @Test fun eligibleOnTheLastDayOfTheWaitingPeriod() = assertTrue(DonationHistory.isEligible(today.minusDays(90), 90, today))
}
