package com.blooddonation.donor.util

import androidx.annotation.StringRes
import com.blooddonation.donor.R
import com.blooddonation.donor.data.model.Gender
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Rules for the donation log and the "next donation" date. */
object DonationRules {
    // Tunisian rule for whole-blood donation (idaraty.tn, "Don du sang total"):
    // at least 8 weeks between two donations for men, 12 weeks for women.
    const val MEN_WAITING_DAYS = 56
    const val WOMEN_WAITING_DAYS = 84
    const val DEFAULT_WAITING_DAYS = WOMEN_WAITING_DAYS // used while the gender is unknown (the safer, longer one)

    fun waitingDaysFor(gender: Gender?): Int = when (gender) {
        Gender.MALE -> MEN_WAITING_DAYS
        Gender.FEMALE -> WOMEN_WAITING_DAYS
        null -> DEFAULT_WAITING_DAYS
    }

    fun nextEligibleDate(last: LocalDate?, waitingDays: Int): LocalDate? = last?.plusDays(waitingDays.toLong())

    fun daysUntil(date: LocalDate, today: LocalDate = LocalDate.now()): Long = ChronoUnit.DAYS.between(today, date)

    // AppStrings needs Android; the English fallback keeps this helper usable in plain JVM unit tests.
    private fun message(@StringRes id: Int, fallback: String): String =
        try { AppStrings.get(id) } catch (_: Throwable) { fallback }

    fun validateDonationDate(date: LocalDate?, existing: List<LocalDate>, today: LocalDate = LocalDate.now()): String? {
        if (date == null) return message(R.string.g1_val_select_date, "Select the donation date")
        if (date.isAfter(today)) return message(R.string.g1_val_future, "The date cannot be in the future")
        if (date in existing) return message(R.string.g1_val_duplicate, "A donation is already logged on this date")
        return null
    }
}

/** Titles are resolved on access, so they follow the language chosen in the app. */
class DonorBadge(@StringRes val titleRes: Int, @StringRes val descriptionRes: Int, val required: Int, val earned: Boolean) {
    val title: String get() = AppStrings.get(titleRes)
    val description: String get() = AppStrings.get(descriptionRes)
}

/** Badges are earned from the number of donations confirmed by hospitals. */
object Badges {
    private data class Def(@StringRes val title: Int, @StringRes val description: Int, val required: Int)

    private val DEFS = listOf(
        Def(R.string.g1_badge_first_title, R.string.g1_badge_first_desc, 1),
        Def(R.string.g1_badge_regular_title, R.string.g1_badge_regular_desc, 3),
        Def(R.string.g1_badge_committed_title, R.string.g1_badge_committed_desc, 5),
        Def(R.string.g1_badge_hero_title, R.string.g1_badge_hero_desc, 10),
        Def(R.string.g1_badge_legend_title, R.string.g1_badge_legend_desc, 25),
    )

    fun forCount(count: Int): List<DonorBadge> =
        DEFS.map { DonorBadge(it.title, it.description, it.required, count >= it.required) }

    /** Donations still needed for the next badge, or null when all are earned. */
    fun nextTarget(count: Int): Int? = DEFS.firstOrNull { count < it.required }?.let { it.required - count }
}
