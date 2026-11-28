package com.blooddonation.donor.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.annotation.PluralsRes
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.blooddonation.donor.R
import androidx.compose.ui.semantics.Role as UiRole
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.blooddonation.donor.appContainer
import com.blooddonation.donor.data.model.DonError
import com.blooddonation.donor.data.model.DonorProfile
import com.blooddonation.donor.data.model.Session
import com.blooddonation.donor.data.local.LocalStore
import com.blooddonation.donor.data.repository.AuthRepository
import com.blooddonation.donor.data.repository.DonationHistoryRepository
import com.blooddonation.donor.reminder.ReminderCoordinator
import com.blooddonation.donor.util.DonationHistory
import com.blooddonation.donor.util.DonationRules
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import com.blooddonation.donor.data.repository.DonorRepository
import com.blooddonation.donor.ui.components.*
import com.blooddonation.donor.ui.card.EmergencyCardDialog
import com.blooddonation.donor.ui.navigation.ROUTE_LEARN
import com.blooddonation.donor.ui.navigation.ROUTE_PROFILE
import com.blooddonation.donor.ui.navigation.ROUTE_REQUESTS
import com.blooddonation.donor.ui.requests.RequestsUiState
import com.blooddonation.donor.ui.requests.RequestsViewModel
import com.blooddonation.donor.ui.theme.*
import com.blooddonation.donor.ui.toUserMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HomeUiState(
    val loading: Boolean = true,
    val error: String? = null,
    val profile: DonorProfile = DonorProfile(),
    val updating: Boolean = false,
    val message: String? = null,
    /** Last donation confirmed by a hospital, and the first day the donor may give blood again. */
    val lastDonation: LocalDate? = null,
    val nextEligible: LocalDate? = null,
) {
    /** True while the waiting period after a confirmed donation is not over: availability is locked off. */
    val resting: Boolean get() = nextEligible != null && nextEligible.isAfter(LocalDate.now())

    val complete: Boolean
        get() = profile.bloodGroup != null && profile.birthDate != null &&
            profile.gender != null && profile.governorate != null
}

class HomeViewModel(
    private val email: String,
    private val donors: DonorRepository,
    private val auth: AuthRepository,
    private val history: DonationHistoryRepository,
    private val store: LocalStore,
    private val reminders: ReminderCoordinator,
) : ViewModel() {
    private val _state = MutableStateFlow(HomeUiState())
    val state: StateFlow<HomeUiState> = _state.asStateFlow()

    /** Called every time the Home tab is shown, so edits made in Profile are reflected. */
    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(error = null) }
            donors.getProfile().fold(
                onSuccess = { p -> applyProfile(p) },
                onFailure = { e ->
                    if (e === DonError.SessionExpired) auth.logout()
                    else _state.update { it.copy(loading = false, error = e.toUserMessage()) }
                },
            )
        }
    }

    /**
     * Donations are confirmed by hospital staff and read from the server. While the waiting period
     * (8 weeks for men, 12 for women) is running, "Available to donate" is switched off automatically.
     */
    private suspend fun applyProfile(p: DonorProfile) {
        val last = history.list().fold(
            onSuccess = { DonationHistory.latestDate(it) },
            onFailure = { store.lastDonation(email).first()?.let { iso -> runCatching { LocalDate.parse(iso) }.getOrNull() } },
        )
        val waiting = DonationRules.waitingDaysFor(p.gender)
        val next = DonationRules.nextEligibleDate(last, waiting)
        val resting = next != null && next.isAfter(LocalDate.now())
        val shown = if (resting) p.copy(available = false) else p

        _state.update { it.copy(loading = false, profile = shown, lastDonation = last, nextEligible = next) }
        store.setLastDonation(email, last?.toString())
        store.setWaitingDays(email, waiting)
        reminders.sync(email)

        // Tell the server too, otherwise the donor would still be matched with requests.
        if (resting && p.available) donors.updateProfile(shown)
    }

    fun setAvailable(value: Boolean) {
        val before = _state.value
        if (!before.complete || before.updating || before.resting) return
        val updated = before.profile.copy(available = value)
        _state.update { it.copy(profile = updated, updating = true) }
        viewModelScope.launch {
            donors.updateProfile(updated).fold(
                onSuccess = { _state.update { it.copy(updating = false) } },
                onFailure = { e ->
                    if (e === DonError.SessionExpired) auth.logout()
                    else _state.update { it.copy(profile = before.profile, updating = false, message = e.toUserMessage()) }
                },
            )
        }
    }

    fun messageShown() = _state.update { it.copy(message = null) }
}

@Composable
fun HomeRoute(session: Session, requestsVm: RequestsViewModel, onNavigate: (String) -> Unit) {
    val container = LocalContext.current.appContainer()
    val vm: HomeViewModel = viewModel(factory = viewModelFactory {
        initializer {
            HomeViewModel(
                session.email, container.donorRepository, container.authRepository,
                container.donationHistoryRepository, container.localStore, container.reminders,
            )
        }
    })
    val state by vm.state.collectAsStateWithLifecycle()
    val requests by requestsVm.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var showCard by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { vm.load() }
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            vm.messageShown()
        }
    }

    Scaffold(
        topBar = { BrandTopBar() },
        snackbarHost = { SnackbarHost(snackbar) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        when {
            state.loading -> Box(Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Crimson)
            }
            state.error != null && state.profile.bloodGroup == null && !state.complete -> Column(
                Modifier.padding(padding).fillMaxSize().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
            ) {
                Banner(state.error!!)
                PrimaryButton(stringResource(R.string.g1_retry), vm::load)
            }
            else -> Column(
                Modifier
                    .padding(padding)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                HomeHero(firstName = session.fullName.trim().substringBefore(' '), state = state)

                if (state.complete) {
                    FormCard {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .toggleable(
                                    value = state.profile.available,
                                    enabled = !state.updating && !state.resting,
                                    role = UiRole.Switch,
                                    onValueChange = vm::setAvailable,
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(stringResource(R.string.g1_home_available_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    stringResource(
                                        when {
                                            state.resting -> R.string.g1_home_available_resting
                                            state.profile.available -> R.string.g1_home_available_on
                                            else -> R.string.g1_home_available_off
                                        },
                                    ),
                                    style = MaterialTheme.typography.bodySmall, color = Muted,
                                )
                            }
                            Switch(
                                checked = state.profile.available, onCheckedChange = null,
                                enabled = !state.resting,
                                colors = SwitchDefaults.colors(checkedTrackColor = Crimson, checkedThumbColor = Color.White),
                            )
                        }
                        if (state.resting) {
                            val next = state.nextEligible!!
                            val days = DonationRules.daysUntil(next)
                            Banner(
                                stringResource(
                                    R.string.g1_home_resting_message,
                                    state.lastDonation?.let(::formatDay).orEmpty(),
                                    formatDay(next),
                                    quantity(R.plurals.g1_in_days, days.toInt()),
                                    DonationRules.waitingDaysFor(state.profile.gender) / 7,
                                ),
                                BannerKind.Success,
                            )
                        }
                    }
                } else {
                    FormCard {
                        SectionTitle(
                            stringResource(R.string.g1_home_incomplete_title),
                            stringResource(R.string.g1_home_incomplete_text),
                        )
                        PrimaryButton(stringResource(R.string.g1_home_incomplete_button), { onNavigate(ROUTE_PROFILE) })
                    }
                }

                FormCard {
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(44.dp).clip(CircleShape).background(Blush),
                            contentAlignment = Alignment.Center,
                        ) { androidx.compose.material3.Icon(Icons.Default.Notifications, contentDescription = null, tint = Crimson) }
                        SectionTitle(requestsTitle(requests), requestsSubtitle(requests))
                    }
                    if (requests.newCount > 0) PrimaryButton(stringResource(R.string.g1_home_btn_new_requests), { onNavigate(ROUTE_REQUESTS) })
                    else SecondaryButton(stringResource(R.string.g1_home_btn_all_requests), { onNavigate(ROUTE_REQUESTS) })
                }

                FormCard {
                    SectionTitle(stringResource(R.string.g1_home_before_title))
                    Tip(stringResource(R.string.g1_home_tip1))
                    Tip(stringResource(R.string.g1_home_tip2))
                    Tip(stringResource(R.string.g1_home_tip3))
                    Text(
                        stringResource(R.string.g1_home_before_note),
                        style = MaterialTheme.typography.bodySmall, color = Muted,
                    )
                }

                FormCard {
                    SectionTitle(
                        stringResource(R.string.g1_home_card_title),
                        stringResource(R.string.g1_home_card_text),
                    )
                    PrimaryButton(stringResource(R.string.g1_home_card_button), { showCard = true })
                }

                SecondaryButton(stringResource(R.string.g1_home_learn), { onNavigate(ROUTE_LEARN) })
            }
        }
    }

    if (showCard) EmergencyCardDialog(session) { showCard = false }
}

/** Plural text; the number is always passed as the first format argument. */
@Composable
private fun quantity(@PluralsRes id: Int, n: Int): String = LocalContext.current.resources.getQuantityString(id, n, n)

@Composable
private fun requestsTitle(r: RequestsUiState): String =
    if (r.newCount > 0) quantity(R.plurals.g1_home_req_title_new, r.newCount) else stringResource(R.string.g1_home_req_title_default)

@Composable
private fun requestsSubtitle(r: RequestsUiState): String = when {
    !r.loaded && r.error != null -> stringResource(R.string.g1_home_req_sub_error)
    !r.loaded -> stringResource(R.string.g1_home_req_sub_loading)
    r.donorBloodGroup == null -> stringResource(R.string.g1_home_req_sub_no_group)
    r.matchingCount == 0 -> stringResource(R.string.g1_home_req_sub_none)
    else -> quantity(R.plurals.g1_home_req_sub_open, r.matchingCount)
}

private fun formatDay(date: LocalDate): String = DateTimeFormatter.ofPattern("d MMM yyyy").format(date)

@Composable
private fun HomeHero(firstName: String, state: HomeUiState) {
    val group = state.profile.bloodGroup
    val status = when {
        !state.complete -> stringResource(R.string.g1_home_status_incomplete)
        state.resting -> stringResource(R.string.g1_home_status_resting, formatDay(state.nextEligible!!))
        state.profile.available -> stringResource(R.string.g1_home_status_available)
        else -> stringResource(R.string.g1_home_status_unavailable)
    }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(BrandGradient)
            .padding(20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(
            Modifier.size(76.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(group?.label ?: "?", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 28.sp)
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                stringResource(R.string.g1_home_hello, firstName), color = Color.White,
                style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold,
            )
            Text(
                if (group == null) stringResource(R.string.g1_home_add_group) else stringResource(R.string.g1_home_group, group.label),
                color = Color.White.copy(alpha = 0.9f),
            )
            Surface(color = Color.White.copy(alpha = 0.2f), shape = CircleShape) {
                Text(
                    status, color = Color.White, style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun Tip(text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
        androidx.compose.material3.Icon(
            Icons.Default.Check, contentDescription = null, tint = Crimson, modifier = Modifier.size(20.dp),
        )
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}
