package com.blooddonation.donor.util

import com.blooddonation.donor.data.model.BloodGroup
import com.blooddonation.donor.data.model.BloodRequest
import com.blooddonation.donor.data.model.Urgency
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class RequestRulesTest {
    private fun req(
        id: Long,
        compatible: Boolean = true,
        urgency: Urgency = Urgency.NORMAL,
        km: Double? = null,
        days: Long = 5,
    ) = BloodRequest(
        id, "H$id", "address", null, 0.0, 0.0, BloodGroup.O_NEG, 1, urgency,
        LocalDate.now().plusDays(days), null, km, compatible,
    )

    private val items = listOf(
        req(1, true, Urgency.NORMAL, 2.0),
        req(2, false, Urgency.CRITICAL, 50.0, 1),
        req(3, true, Urgency.URGENT, null, 3),
        req(4, true, Urgency.URGENT, 10.0, 3),
        req(5, true, Urgency.CRITICAL, 30.0, 2),
        req(6, true, Urgency.URGENT, 10.0, 3),
    )

    // ---- "new requests" counter ----

    @Test fun nothingIsNewOnTheFirstLoad() = assertEquals(0, RequestRules.countNew(items, null))

    @Test fun onlyNewerRequestsTheDonorCanServeAreCounted() =
        assertEquals(3, RequestRules.countNew(items, 3L)) // 4, 5, 6 (request 2 is not compatible)

    @Test fun nothingIsNewOnceEverythingWasSeen() = assertEquals(0, RequestRules.countNew(items, 6L))

    @Test fun emptyListHasNothingNew() = assertEquals(0, RequestRules.countNew(emptyList(), 0L))

    // ---- ordering and filters ----

    @Test fun mostUrgentFirstCompatibleBeforeTheRest() =
        assertEquals(listOf(5L, 6L, 4L, 3L, 1L, 2L), RequestRules.arrange(items, false, null, false).map { it.id })

    @Test fun onlyMineHidesRequestsTheGroupCannotServe() =
        assertEquals(listOf(5L, 6L, 4L, 3L, 1L), RequestRules.arrange(items, true, null, false).map { it.id })

    @Test fun nearestFirstPutsUnknownDistanceLast() =
        assertEquals(listOf(1L, 6L, 4L, 5L, 2L, 3L), RequestRules.arrange(items, false, null, true).map { it.id })

    @Test fun radiusKeepsOnlyRequestsWithinReach() =
        assertEquals(listOf(6L, 4L, 1L), RequestRules.arrange(items, false, 10, false).map { it.id })

    @Test fun radiusAndOnlyMineCombine() =
        assertEquals(listOf(1L, 6L, 4L, 5L), RequestRules.arrange(items, true, 30, true).map { it.id })

    // ---- text ----

    @Test fun distanceText() {
        assertNull(RequestRules.formatDistance(null))
        assertEquals("< 1 km", RequestRules.formatDistance(0.4))
        assertEquals("4.2 km", RequestRules.formatDistance(4.2))
        assertEquals("38 km", RequestRules.formatDistance(37.6))
    }

    @Test fun dueText() {
        val today = LocalDate.of(2026, 11, 1)
        assertEquals("Today", RequestRules.dueText(today, today))
        assertEquals("Tomorrow", RequestRules.dueText(today.plusDays(1), today))
        assertEquals("In 3 days", RequestRules.dueText(today.plusDays(3), today))
        assertEquals("11 Nov 2026", RequestRules.dueText(today.plusDays(10), today))
        assertEquals("-", RequestRules.dueText(null, today))
    }

    @Test fun pluralText() {
        assertEquals("1 new request", RequestRules.plural(1, "new request"))
        assertEquals("3 new requests", RequestRules.plural(3, "new request"))
    }

    // ---- distance ----

    @Test fun tunisToSfaxIsAbout235Km() {
        val km = Geo.distanceKm(36.8065, 10.1815, 34.7406, 10.7603)
        assertTrue(km in 225.0..245.0)
    }

    @Test fun roundsToOneDecimal() = assertEquals(4.2, Geo.round1(4.249), 0.0001)
}
