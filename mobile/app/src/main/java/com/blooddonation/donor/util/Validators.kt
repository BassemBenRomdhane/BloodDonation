package com.blooddonation.donor.util

import com.blooddonation.donor.R
import java.time.LocalDate
import java.time.Period

/** Pure validation rules (client-side mirror of the server rules). Return an error message or null. */
object Validators {
    // ASSUMPTION: the spec says "plage autorisée" without numbers; 18–65 is the usual donation range.
    const val MIN_AGE = 18
    const val MAX_AGE = 65

    /** Translated message; on a plain JVM (unit tests, no Android resources) a generic text is returned instead. */
    private fun msg(@androidx.annotation.StringRes id: Int, vararg args: Any): String =
        runCatching { AppStrings.get(id, *args) }.getOrDefault("Invalid value")

    private val EMAIL = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")
    private val PHONE = Regex("^(\\+216)?\\d{8}$")

    fun fullName(v: String): String? =
        if (v.trim().length < 2) msg(R.string.g4_val_full_name) else null

    fun email(v: String): String? =
        if (!EMAIL.matches(v.trim())) msg(R.string.g4_val_email) else null

    fun phone(v: String): String? =
        if (!PHONE.matches(v.filterNot { it == ' ' })) msg(R.string.g4_val_phone) else null

    fun password(v: String): String? = when {
        v.length < 8 -> msg(R.string.g4_val_password_min)
        v.none { it.isLetter() } || v.none { it.isDigit() } -> msg(R.string.g4_val_password_mix)
        else -> null
    }

    fun birthDate(date: LocalDate?, today: LocalDate = LocalDate.now()): String? {
        if (date == null) return msg(R.string.g4_val_birth_select)
        if (date.isAfter(today)) return msg(R.string.g4_val_birth_future)
        val age = Period.between(date, today).years
        return if (age < MIN_AGE || age > MAX_AGE) msg(R.string.g4_val_birth_range, MIN_AGE, MAX_AGE) else null
    }
}
