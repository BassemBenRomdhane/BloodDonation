package com.blooddonation.donor.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.blooddonation.donor.appContainer
import com.blooddonation.donor.data.local.SessionState
import com.blooddonation.donor.reminder.ReminderScheduler
import com.blooddonation.donor.ui.auth.LoginRoute
import com.blooddonation.donor.ui.auth.RegisterRoute

private const val LOGIN = "login?registered={registered}"
private const val REGISTER = "register"

/** The session decides which part of the app is shown: logged out → auth screens, logged in → donor home. */
@Composable
fun AppRoot() {
    val context = LocalContext.current
    val container = context.appContainer()
    val store = container.sessionStore
    val state by store.state.collectAsStateWithLifecycle(initialValue = SessionState.Loading)

    when (val s = state) {
        SessionState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        SessionState.LoggedOut -> {
            // Nobody is logged in: no reminder must fire on this phone.
            LaunchedEffect(Unit) { ReminderScheduler.cancel(context) }
            AuthNavHost()
        }
        is SessionState.LoggedIn -> {
            LaunchedEffect(s.session.email) { container.reminders.sync(s.session.email) }
            DonorHost(s.session)
        }
    }
}

@Composable
private fun AuthNavHost() {
    val nav = rememberNavController()
    NavHost(nav, startDestination = LOGIN) {
        composable(
            LOGIN,
            arguments = listOf(navArgument("registered") { type = NavType.BoolType; defaultValue = false }),
        ) { entry ->
            LoginRoute(
                registered = entry.arguments?.getBoolean("registered") ?: false,
                onCreateAccount = { nav.navigate(REGISTER) },
            )
        }
        composable(REGISTER) {
            RegisterRoute(
                onBack = { nav.popBackStack() },
                // US01 step 6: after sign-up, go back to the login screen
                onRegistered = {
                    nav.navigate("login?registered=true") { popUpTo(LOGIN) { inclusive = true } }
                },
            )
        }
    }
}
