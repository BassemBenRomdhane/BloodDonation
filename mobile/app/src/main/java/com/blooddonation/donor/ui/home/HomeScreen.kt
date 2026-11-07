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
import androidx.compose.ui.platform.LocalContext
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
import com.blooddonation.donor.data.repository.AuthRepository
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
import com.blooddonation.donor.util.RequestRules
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
) {
    val complete: Boolean
        get() = profile.bloodGroup != null && profile.birthDate != null &&
            profile.gender != null && profile.governorate != null
}

class HomeViewModel(
    private val donors: DonorRepository,
    private val auth: AuthRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(HomeUiState())
    val state: StateFlow<HomeUiState> = _state.asStateFlow()

    /** Called every time the Home tab is shown, so edits made in Profile are reflected. */
    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(error = null) }
            donors.getProfile().fold(
                onSuccess = { p -> _state.update { it.copy(loading = false, profile = p) } },
                onFailure = { e ->
                    if (e === DonError.SessionExpired) auth.logout()
                    else _state.update { it.copy(loading = false, error = e.toUserMessage()) }
                },
            )
        }
    }

    fun setAvailable(value: Boolean) {
        val before = _state.value
        if (!before.complete || before.updating) return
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
        initializer { HomeViewModel(container.donorRepository, container.authRepository) }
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
                PrimaryButton("Retry", vm::load)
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
                                    enabled = !state.updating,
                                    role = UiRole.Switch,
                                    onValueChange = vm::setAvailable,
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("Available to donate", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    if (state.profile.available) "You can be matched with urgent requests."
                                    else "You won't be contacted until you turn this on.",
                                    style = MaterialTheme.typography.bodySmall, color = Muted,
                                )
                            }
                            Switch(
                                checked = state.profile.available, onCheckedChange = null,
                                colors = SwitchDefaults.colors(checkedTrackColor = Crimson, checkedThumbColor = Color.White),
                            )
                        }
                    }
                } else {
                    FormCard {
                        SectionTitle(
                            "Complete your profile",
                            "Add your blood group, date of birth, gender and location so you can be matched with urgent requests.",
                        )
                        PrimaryButton("Complete profile", { onNavigate(ROUTE_PROFILE) })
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
                    if (requests.newCount > 0) PrimaryButton("See new requests", { onNavigate(ROUTE_REQUESTS) })
                    else SecondaryButton("See blood requests", { onNavigate(ROUTE_REQUESTS) })
                }

                FormCard {
                    SectionTitle("Before you donate")
                    Tip("One donation can help save up to 3 lives.")
                    Tip("Eat a light meal and drink water beforehand.")
                    Tip("Bring an ID and get a good night's sleep.")
                    Text(
                        "Eligibility rules are decided by the blood donation centre. Follow the advice of its staff.",
                        style = MaterialTheme.typography.bodySmall, color = Muted,
                    )
                }

                FormCard {
                    SectionTitle(
                        "Emergency blood card",
                        "Your blood group and phone on one screen, ready to show to medical staff. A copy is kept on your phone after the first load.",
                    )
                    PrimaryButton("Show my card", { showCard = true })
                }

                SecondaryButton("Learn about blood donation", { onNavigate(ROUTE_LEARN) })
            }
        }
    }

    if (showCard) EmergencyCardDialog(session) { showCard = false }
}

private fun requestsTitle(r: RequestsUiState): String =
    if (r.newCount > 0) "${RequestRules.plural(r.newCount, "new request")} for you" else "Blood requests"

private fun requestsSubtitle(r: RequestsUiState): String = when {
    !r.loaded && r.error != null -> "Couldn't check for requests. Open the list to try again."
    !r.loaded -> "Checking for requests…"
    r.donorBloodGroup == null -> "Add your blood group in your profile to see the requests you can help with."
    r.matchingCount == 0 -> "No open request matches your blood group right now."
    else -> "${RequestRules.plural(r.matchingCount, "open request")} your blood group can help with."
}

@Composable
private fun HomeHero(firstName: String, state: HomeUiState) {
    val group = state.profile.bloodGroup
    val status = when {
        !state.complete -> "Profile incomplete"
        state.profile.available -> "Available to donate"
        else -> "Not available"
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
                "Hello, $firstName", color = Color.White,
                style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold,
            )
            Text(
                if (group == null) "Add your blood group to get started" else "Blood group ${group.label}",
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
