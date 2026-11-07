package com.blooddonation.donor.util

import java.time.LocalDate
import java.time.Period

/** Pure validation rules (client-side mirror of the server rules). Return an error message or null. */
object Validators {
    // ASSUMPTION: the spec says "plage autorisée" without numbers; 18–65 is the usual donation range.
    const val MIN_AGE = 18
    const val MAX_AGE = 65

    private val EMAIL = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")
    private val PHONE = Regex("^(\\+216)?\\d{8}$")

    fun fullName(v: String): String? =
        if (v.trim().length < 2) "Enter your full name" else null

    fun email(v: String): String? =
        if (!EMAIL.matches(v.trim())) "Enter a valid e-mail address" else null

    fun phone(v: String): String? =
        if (!PHONE.matches(v.filterNot { it == ' ' })) "Enter a valid phone number (8 digits)" else null

    fun password(v: String): String? = when {
        v.length < 8 -> "At least 8 characters"
        v.none { it.isLetter() } || v.none { it.isDigit() } -> "Use letters and digits"
        else -> null
    }

    fun birthDate(date: LocalDate?, today: LocalDate = LocalDate.now()): String? {
        if (date == null) return "Select your date of birth"
        if (date.isAfter(today)) return "Date of birth cannot be in the future"
        val age = Period.between(date, today).years
        return if (age < MIN_AGE || age > MAX_AGE) "Donors must be between $MIN_AGE and $MAX_AGE years old" else null
    }
}
