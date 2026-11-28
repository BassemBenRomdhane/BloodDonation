package com.blooddonation.donor

import android.content.Context
import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.blooddonation.donor.data.local.LocalStore
import com.blooddonation.donor.lock.AppLockGate
import com.blooddonation.donor.ui.theme.DonorTheme
import com.blooddonation.donor.util.AppLanguage
import com.blooddonation.donor.util.AppStrings
import com.blooddonation.donor.util.LocaleHelper
import com.blooddonation.donor.util.ProvideAppLanguage
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

/**
 * Base class of every screen-level activity of the app ([MainActivity], [RequestDetailActivity]).
 * It applies the language chosen in the app, the edge-to-edge bars, the theme and the biometric lock,
 * so each activity only provides its own content. FragmentActivity is needed by BiometricPrompt.
 */
abstract class DonorActivity : FragmentActivity() {

    /** The language chosen in the app (kept in DataStore) is applied before the first screen is drawn. */
    private var initialLanguage = AppLanguage.SYSTEM

    override fun attachBaseContext(newBase: Context) {
        initialLanguage = runBlocking { LocalStore(newBase).language.first() }
        val wrapped = LocaleHelper.wrap(newBase, initialLanguage)
        AppStrings.context = wrapped
        super.attachBaseContext(wrapped)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )
    }

    /** Sets [content] inside the language, theme and app-lock wrappers shared by all activities. */
    protected fun setDonorContent(content: @Composable () -> Unit) {
        setContent {
            // Follows the language stored in DataStore, so choosing one in the menu updates the screen immediately.
            val language by appContainer().localStore.language
                .collectAsStateWithLifecycle(initialValue = initialLanguage)
            ProvideAppLanguage(language) { DonorTheme { AppLockGate { content() } } }
        }
    }
}
