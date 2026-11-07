package com.blooddonation.donor.util

import com.blooddonation.donor.data.model.BloodGroup
import com.blooddonation.donor.data.model.BloodGroup.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CompatibilityTest {
    @Test fun oNegativeIsUniversalDonor() =
        assertEquals(BloodGroup.entries.toSet(), Compatibility.canDonateTo(O_NEG).toSet())

    @Test fun abPositiveIsUniversalRecipient() =
        assertEquals(BloodGroup.entries.toSet(), Compatibility.canReceiveFrom(AB_POS).toSet())

    @Test fun aPositiveDonatesToAPositiveAndAbPositiveOnly() =
        assertEquals(setOf(A_POS, AB_POS), Compatibility.canDonateTo(A_POS).toSet())

    @Test fun bNegativeReceivesFromBNegativeAndONegativeOnly() =
        assertEquals(setOf(B_NEG, O_NEG), Compatibility.canReceiveFrom(B_NEG).toSet())

    @Test fun abNegativeReceivesFromAllNegatives() =
        assertEquals(setOf(A_NEG, B_NEG, AB_NEG, O_NEG), Compatibility.canReceiveFrom(AB_NEG).toSet())

    @Test fun everyGroupCanGiveToItself() =
        assertTrue(BloodGroup.entries.all { Compatibility.canGive(it, it) })
}
