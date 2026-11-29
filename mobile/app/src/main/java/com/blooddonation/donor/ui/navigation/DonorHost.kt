package com.blooddonation.donor.ui.navigation

import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import kotlinx.coroutines.launch
import com.blooddonation.donor.ui.components.LocalTopBarMenu
import com.blooddonation.donor.ui.components.MenuAction
import com.blooddonation.donor.ui.components.LanguageDialog
import com.blooddonation.donor.ui.history.DonationHistoryRoute
import com.blooddonation.donor.R
import com.blooddonation.donor.util.AppLanguage
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.blooddonation.donor.appContainer
import com.blooddonation.donor.data.model.Session
import com.blooddonation.donor.ui.donations.DonationsRoute
import com.blooddonation.donor.ui.learn.LearnRoute
import com.blooddonation.donor.ui.offers.OfferNotifier
import com.blooddonation.donor.ui.offers.OfferPrompt
import com.blooddonation.donor.ui.offers.OffersViewModel
import com.blooddonation.donor.ui.offers.syncGpsLocation
import com.blooddonation.donor.ui.home.HomeRoute
import com.blooddonation.donor.ui.profile.ProfileRoute
import com.blooddonation.donor.ui.requests.RequestsRoute
import com.blooddonation.donor.ui.requests.RequestsViewModel
import com.blooddonation.donor.ui.settings.SettingsRoute
import com.blooddonation.donor.ui.theme.Blush
import com.blooddonation.donor.ui.theme.Crimson
import com.blooddonation.donor.ui.theme.Muted
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow

const val ROUTE_HOME = "home"
const val ROUTE_REQUESTS = "requests"
const val ROUTE_DONATIONS = "donations"
const val ROUTE_LEARN = "learn"
const val ROUTE_HISTORY = "history"
const val ROUTE_PROFILE = "profile"
const val ROUTE_SETTINGS = "settings"

/**
 * One tab of the bottom bar. [content] receives a function to jump to another tab.
 * [badge] is a live counter drawn on the icon (hidden at 0); [showInBar] = false keeps the screen reachable
 * with go(route) but leaves it out of the bar (a bar should have at most 5 items).
 */
data class NavTab(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val badge: StateFlow<Int>? = null,
    val showInBar: Boolean = true,
    val content: @Composable (go: (String) -> Unit) -> Unit,
)

@Composable
fun BottomNavHost(
    tabs: List<NavTab>,
    /** Screens that are not tabs (detail screens that receive arguments). */
    extraRoutes: NavGraphBuilder.(NavHostController) -> Unit = {},
    /** Entries of the three-dots menu; receives the same navigation function as the tabs. */
    menu: (go: (String) -> Unit) -> List<MenuAction> = { emptyList() },
) {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val destination = backStack?.destination

    val tabRoutes = tabs.map { it.route }.toSet()
    val go: (String) -> Unit = { route ->
        if (route in tabRoutes) {
            nav.navigate(route) {
                popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        } else {
            // Not a tab (a detail screen): simply stack it, the back button returns to the list.
            nav.navigate(route) { launchSingleTop = true }
        }
    }

    CompositionLocalProvider(LocalTopBarMenu provides menu(go)) {
    Scaffold(
        // Each screen draws its own top bar and handles the status-bar inset itself.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(containerColor = Color.White) {
                tabs.filter { it.showInBar }.forEach { tab ->
                    NavigationBarItem(
                        selected = destination?.hierarchy?.any { it.route == tab.route } == true,
                        onClick = { go(tab.route) },
                        icon = {
                            val count = tab.badge?.collectAsStateWithLifecycle()?.value ?: 0
                            if (count > 0) {
                                BadgedBox(badge = { Badge { Text(if (count > 9) "9+" else count.toString()) } }) {
                                    Icon(tab.icon, contentDescription = null)
                                }
                            } else {
                                Icon(tab.icon, contentDescription = null)
                            }
                        },
                        label = { Text(tab.label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Crimson,
                            selectedTextColor = Crimson,
                            indicatorColor = Blush,
                            unselectedIconColor = Muted,
                            unselectedTextColor = Muted,
                        ),
                    )
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = tabs.first().route,
            modifier = Modifier.padding(padding).consumeWindowInsets(padding),
        ) {
            tabs.forEach { tab ->
                composable(tab.route) { tab.content(go) }
            }
            extraRoutes(nav)
        }
    }
    }
}

/** How often the list of requests is refreshed while the app is open. */
private const val REFRESH_EVERY_MS = 60_000L

/** How often the app asks whether a hospital sent this donor a request, and how often it saves the GPS position. */
private const val OFFERS_EVERY_MS = 10_000L
private const val GPS_EVERY_MS = 300_000L

/** Donor: Home · Requests · Donations · Profile · Settings. Learn is opened from Home (it is not in the bar). */
@Composable
fun DonorHost(session: Session) {
    val container = LocalContext.current.appContainer()
    // One instance per account, shared by the badge on the bar, the Home summary and the Requests screen.
    val requestsVm: RequestsViewModel = viewModel(
        key = "requests-${session.email}",
        factory = viewModelFactory {
            initializer {
                RequestsViewModel(session.email, container.requestsRepository, container.authRepository, container.localStore)
            }
        },
    )
    // Requests sent to this donor one at a time (accept / decline). A notification is posted for each new one.
    val appContext = LocalContext.current.applicationContext
    val offersVm: OffersViewModel = viewModel(
        key = "offers-${session.email}",
        factory = viewModelFactory {
            initializer {
                OffersViewModel(container.offersRepository, container.authRepository) { OfferNotifier.show(appContext, it) }
            }
        },
    )

    // Not tied to the screen being visible: it keeps running while the app is alive in the background.
    LaunchedEffect(offersVm) {
        while (true) {
            offersVm.refresh()
            delay(OFFERS_EVERY_MS)
        }
    }
    // Saves the real GPS position (when allowed) so the "closest donor" choice stays right.
    LaunchedEffect(Unit) {
        while (true) {
            syncGpsLocation(appContext, container.donorRepository)
            delay(GPS_EVERY_MS)
        }
    }

    // Look for new requests whenever the app is in the foreground: right away, then every minute.
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle, requestsVm) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                requestsVm.refresh()
                delay(REFRESH_EVERY_MS)
            }
        }
    }

    // Overflow menu (three dots) shared by the top bar of every screen.
    val scope = rememberCoroutineScope()
    var confirmLogout by remember { mutableStateOf(false) }
    var showLanguage by remember { mutableStateOf(false) }
    val language by container.localStore.language.collectAsStateWithLifecycle(initialValue = AppLanguage.SYSTEM)
    // LocalContext is wrapped by ProvideAppLanguage, so it always carries the language chosen in the app
    val uiContext = LocalContext.current

    BottomNavHost(
        menu = { go ->
            listOf(
                MenuAction(uiContext.getString(R.string.menu_history)) { go(ROUTE_HISTORY) },
                MenuAction(uiContext.getString(R.string.menu_learn)) { go(ROUTE_LEARN) },
                MenuAction(uiContext.getString(R.string.nav_settings)) { go(ROUTE_SETTINGS) },
                MenuAction(uiContext.getString(R.string.menu_language)) { showLanguage = true },
                MenuAction(uiContext.getString(R.string.menu_logout)) { confirmLogout = true },
            )
        },
        extraRoutes = { _ ->
            composable(ROUTE_HISTORY) { DonationHistoryRoute(session) }
        },
        tabs = listOf(
            NavTab(ROUTE_HOME, stringResource(R.string.nav_home), Icons.Default.Home) { go -> HomeRoute(session, requestsVm, onNavigate = go) },
            NavTab(ROUTE_REQUESTS, stringResource(R.string.nav_requests), Icons.Default.Notifications, badge = requestsVm.badge) { go ->
                RequestsRoute(requestsVm, onNavigate = go)
            },
            NavTab(ROUTE_DONATIONS, stringResource(R.string.nav_donations), Icons.Default.Favorite) { _ -> DonationsRoute(session) },
            NavTab(ROUTE_PROFILE, stringResource(R.string.nav_profile), Icons.Default.Person) { _ -> ProfileRoute(session) },
            NavTab(ROUTE_SETTINGS, stringResource(R.string.nav_settings), Icons.Default.Settings) { _ -> SettingsRoute(allowDelete = true) },
            NavTab(ROUTE_LEARN, stringResource(R.string.menu_learn), Icons.Default.Info, showInBar = false) { _ -> LearnRoute() },
        )
    )
    OfferPrompt(offersVm)

    if (showLanguage) {
        LanguageDialog(
            current = language,
            onSelect = { chosen ->
                showLanguage = false
                if (chosen != language) {
                    scope.launch {
                        container.localStore.setLanguage(chosen)
                        // No recreate needed: ProvideAppLanguage (MainActivity) re-renders every screen
                        // and the text direction as soon as the stored language changes.
                    }
                }
            },
            onDismiss = { showLanguage = false },
        )
    }

    if (confirmLogout) {
        AlertDialog(
            onDismissRequest = { confirmLogout = false },
            title = { Text(stringResource(R.string.g4_logout_title)) },
            text = { Text(stringResource(R.string.g4_logout_text)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmLogout = false
                    scope.launch { container.authRepository.logout() }
                }) { Text(stringResource(R.string.menu_logout), color = Crimson) }
            },
            dismissButton = { TextButton(onClick = { confirmLogout = false }) { Text(stringResource(R.string.g4_cancel), color = Muted) } },
        )
    }
}
