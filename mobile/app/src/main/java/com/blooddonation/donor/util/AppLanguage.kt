package com.blooddonation.donor.util

import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.content.res.Resources
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import java.util.Locale

/** Interface languages offered by the app (the choice is kept in DataStore). */
enum class AppLanguage(val code: String, val nativeName: String) {
    SYSTEM("", ""),
    ENGLISH("en", "English"),
    FRENCH("fr", "Français"),
    ARABIC("ar", "العربية");

    companion object {
        /** Unknown or missing code -> follow the phone language. */
        fun fromCode(code: String?): AppLanguage = entries.firstOrNull { it.code == code } ?: SYSTEM
    }
}

/** Applies the chosen language to a Context (Arabic switches the layout to right-to-left). */
object LocaleHelper {
    fun wrap(base: Context, language: AppLanguage): Context {
        if (language == AppLanguage.SYSTEM) return base
        val locale = Locale.forLanguageTag(language.code)
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        return base.createConfigurationContext(config)
    }
}

/**
 * Re-skins the whole UI as soon as [language] changes, without recreating the activity:
 * strings, text direction (Arabic = right-to-left) and the configuration all switch live.
 * The wrapper still unwraps to the real activity, so findActivity() (biometric prompt) keeps working.
 */
@Composable
fun ProvideAppLanguage(language: AppLanguage, content: @Composable () -> Unit) {
    val base = LocalContext.current
    val localized = remember(base, language) {
        val config = Configuration(base.resources.configuration)
        val locale = if (language == AppLanguage.SYSTEM) {
            Resources.getSystem().configuration.locales[0]
        } else {
            Locale.forLanguageTag(language.code)
        }
        Locale.setDefault(locale)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        val resources = base.createConfigurationContext(config).resources
        object : ContextWrapper(base) {
            override fun getResources(): Resources = resources
        } to config
    }
    // Non-composable code (view models, notifications) reads its text through AppStrings.
    SideEffect { AppStrings.context = localized.first }
    val direction = if (localized.second.layoutDirection == android.view.View.LAYOUT_DIRECTION_RTL) {
        LayoutDirection.Rtl
    } else {
        LayoutDirection.Ltr
    }
    CompositionLocalProvider(
        LocalContext provides localized.first,
        LocalConfiguration provides localized.second,
        LocalLayoutDirection provides direction,
        content = content,
    )
}
