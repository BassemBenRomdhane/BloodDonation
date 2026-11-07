package com.blooddonation.donor.util

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class ValidatorsTest {
    private val today = LocalDate.of(2026, 10, 29)

    @Test fun birthDateInFutureIsRejected() = assertNotNull(Validators.birthDate(today.plusDays(1), today))
    @Test fun missingBirthDateIsRejected() = assertNotNull(Validators.birthDate(null, today))
    @Test fun under18IsRejected() = assertNotNull(Validators.birthDate(today.minusYears(18).plusDays(1), today))
    @Test fun exactly18IsAccepted() = assertNull(Validators.birthDate(today.minusYears(18), today))
    @Test fun over65IsRejected() = assertNotNull(Validators.birthDate(today.minusYears(66), today))
    @Test fun typicalAdultIsAccepted() = assertNull(Validators.birthDate(LocalDate.of(1999, 12, 4), today))

    @Test fun emailRules() {
        assertNull(Validators.email("donor@don.tn"))
        assertNotNull(Validators.email("donor@"))
        assertNotNull(Validators.email("not an email"))
    }

    @Test fun phoneRules() {
        assertNull(Validators.phone("12345678"))
        assertNull(Validators.phone("+216 12 345 678"))
        assertNotNull(Validators.phone("1234"))
    }

    @Test fun passwordRules() {
        assertNull(Validators.password("Donor123"))
        assertNotNull(Validators.password("short1"))
        assertNotNull(Validators.password("onlyletters"))
        assertNotNull(Validators.password("12345678"))
    }
}
