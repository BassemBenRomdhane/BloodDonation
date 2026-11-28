package com.blooddonation.donor.util

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.blooddonation.donor.data.local.LocalStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

/**
 * Translated text for code that has no Compose context (view models, validators, enum labels, notifications).
 *
 * - In a composable prefer `stringResource(R.string.x)`.
 * - Anywhere else use `AppStrings.get(R.string.x, arg1, ...)`.
 *
 * [context] is a state: a composable that calls [get] is recomposed when the language changes.
 */
object AppStrings {
    /** Context carrying the language chosen in the app; set by MainActivity and ProvideAppLanguage. */
    var context: Context? by mutableStateOf(null)

    private var app: Context? = null
    private var backgroundContext: Context? = null

    /** Called once from Application.onCreate. */
    fun init(application: Context) {
        app = application.applicationContext
    }

    fun get(@StringRes id: Int, vararg args: Any): String = resolve().getString(id, *args)

    private fun resolve(): Context {
        context?.let { return it }
        // No activity yet (a background worker, a notification): read the saved language ourselves.
        backgroundContext?.let { return it }
        val base = checkNotNull(app) { "AppStrings.init() was not called" }
        val language = runCatching { runBlocking { LocalStore(base).language.first() } }.getOrDefault(AppLanguage.SYSTEM)
        return LocaleHelper.wrap(base, language).also { backgroundContext = it }
    }

    /** Forget the cached background context (the language changed while no activity was alive). */
    fun invalidate() { backgroundContext = null }
}
