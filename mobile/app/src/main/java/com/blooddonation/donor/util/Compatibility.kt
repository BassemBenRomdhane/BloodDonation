package com.blooddonation.donor.util

import com.blooddonation.donor.data.model.BloodGroup
import com.blooddonation.donor.data.model.BloodGroup.*

/** Red-blood-cell (whole blood) compatibility: the donor's antigens must all be present in the recipient. */
object Compatibility {
    private fun BloodGroup.hasA() = this == A_POS || this == A_NEG || this == AB_POS || this == AB_NEG
    private fun BloodGroup.hasB() = this == B_POS || this == B_NEG || this == AB_POS || this == AB_NEG
    private fun BloodGroup.rhPositive() = name.endsWith("_POS")

    fun canGive(donor: BloodGroup, recipient: BloodGroup): Boolean =
        (!donor.hasA() || recipient.hasA()) &&
            (!donor.hasB() || recipient.hasB()) &&
            (!donor.rhPositive() || recipient.rhPositive())

    fun canDonateTo(group: BloodGroup): List<BloodGroup> = BloodGroup.entries.filter { canGive(group, it) }

    fun canReceiveFrom(group: BloodGroup): List<BloodGroup> = BloodGroup.entries.filter { canGive(it, group) }
}
