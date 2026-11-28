package com.blooddonation.donor.util

import org.junit.Assert.assertEquals
import org.junit.Test

class AppLanguageTest {
    @Test fun knownCodesAreFound() {
        assertEquals(AppLanguage.FRENCH, AppLanguage.fromCode("fr"))
        assertEquals(AppLanguage.ARABIC, AppLanguage.fromCode("ar"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromCode("en"))
    }

    @Test fun missingOrUnknownCodeFollowsThePhone() {
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromCode(null))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromCode(""))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromCode("de"))
    }
}
