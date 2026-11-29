package com.blooddonation.donor.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class DonationRulesTest {
    private val today = LocalDate.of(2026, 10, 29)

    @Test fun nextDateIsLastPlusWaitingPeriod() =
        assertEquals(LocalDate.of(2027, 1, 27), DonationRules.nextEligibleDate(today, 90))

    @Test fun noDonationMeansNoNextDate() = assertNull(DonationRules.nextEligibleDate(null, 90))

    @Test fun daysUntilCountsCalendarDays() =
        assertEquals(10L, DonationRules.daysUntil(today.plusDays(10), today))

    @Test fun futureDonationIsRejected() =
        assertNotNull(DonationRules.validateDonationDate(today.plusDays(1), emptyList(), today))

    @Test fun missingDateIsRejected() = assertNotNull(DonationRules.validateDonationDate(null, emptyList(), today))

    @Test fun duplicateDateIsRejected() =
        assertNotNull(DonationRules.validateDonationDate(today, listOf(today), today))

    @Test fun validDateIsAccepted() =
        assertNull(DonationRules.validateDonationDate(today.minusDays(5), listOf(today), today))

    @Test fun badgesFollowTheDonationCount() {
        assertEquals(0, Badges.forCount(0).count { it.earned })
        assertEquals(1, Badges.forCount(1).count { it.earned })
        assertEquals(2, Badges.forCount(3).count { it.earned })
        assertEquals(5, Badges.forCount(25).count { it.earned })
    }

    @Test fun nextBadgeTarget() {
        assertEquals(1, Badges.nextTarget(0))
        assertEquals(2, Badges.nextTarget(1))
        assertNull(Badges.nextTarget(25))
    }

    @Test fun waitingPeriodFollowsTheGender() {
        assertEquals(56, DonationRules.waitingDaysFor(com.blooddonation.donor.data.model.Gender.MALE))
        assertEquals(84, DonationRules.waitingDaysFor(com.blooddonation.donor.data.model.Gender.FEMALE))
        assertEquals(84, DonationRules.waitingDaysFor(null))
    }
}
