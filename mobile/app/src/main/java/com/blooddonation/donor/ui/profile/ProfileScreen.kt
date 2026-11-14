package com.blooddonation.donor.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role as UiRole
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.blooddonation.donor.appContainer
import com.blooddonation.donor.data.model.*
import com.blooddonation.donor.data.repository.AuthRepository
import com.blooddonation.donor.data.repository.DonorRepository
import com.blooddonation.donor.ui.components.*
import com.blooddonation.donor.ui.theme.*
import com.blooddonation.donor.ui.toUserMessage
import com.blooddonation.donor.util.Validators
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.blooddonation.donor.util.currentLocation

data class ProfileErrors(
    val bloodGroup: String? = null,
    val birthDate: String? = null,
    val gender: String? = null,
    val location: String? = null,
) {
    val any get() = listOf(bloodGroup, birthDate, gender, location).any { it != null }
}

data class ProfileUiState(
    val loading: Boolean = true,
    val loadError: String? = null,
    val bloodGroup: BloodGroup? = null,
    val birthDate: LocalDate? = null,
    val gender: Gender? = null,
    val governorate: Governorate? = null,
    val available: Boolean = true,
    val errors: ProfileErrors = ProfileErrors(),
    val saving: Boolean = false,

    val locating: Boolean = false,
    val message: String? = null,
)

class ProfileViewModel(
    private val donors: DonorRepository,
    private val auth: AuthRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(ProfileUiState())
    val state: StateFlow<ProfileUiState> = _state.asStateFlow()

    init { load() }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, loadError = null) }
            donors.getProfile().fold(
                onSuccess = { p ->
                    _state.update {
                        it.copy(
                            loading = false, bloodGroup = p.bloodGroup, birthDate = p.birthDate,
                            gender = p.gender, governorate = p.governorate, available = p.available,
                        )
                    }
                },
                onFailure = { e ->
                    if (e === DonError.SessionExpired) auth.logout()
                    else _state.update { it.copy(loading = false, loadError = e.toUserMessage()) }
                },
            )
        }
    }

    fun onBloodGroup(v: BloodGroup) = _state.update { it.copy(bloodGroup = v, errors = it.errors.copy(bloodGroup = null)) }
    fun onBirthDate(v: LocalDate) = _state.update { it.copy(birthDate = v, errors = it.errors.copy(birthDate = null)) }
    fun onGender(v: Gender) = _state.update { it.copy(gender = v, errors = it.errors.copy(gender = null)) }
    fun onGovernorate(v: Governorate) = _state.update { it.copy(governorate = v, errors = it.errors.copy(location = null)) }
    fun onAvailable(v: Boolean) = _state.update { it.copy(available = v) }

    fun onLocating(v: Boolean) = _state.update { it.copy(locating = v) }
    fun onGps(lat: Double, lng: Double) = _state.update {
        it.copy(
            governorate = Governorates.nearest(lat, lng).copy(latitude = lat, longitude = lng),
            locating = false, errors = it.errors.copy(location = null),
        )
    }
    fun onGpsFailed(message: String) = _state.update { it.copy(locating = false, message = message) }
    fun messageShown() = _state.update { it.copy(message = null) }

    fun save() {
        val s = _state.value
        if (s.saving) return
        val errors = ProfileErrors(
            bloodGroup = if (s.bloodGroup == null) "Select your blood group" else null,
            birthDate = Validators.birthDate(s.birthDate),
            gender = if (s.gender == null) "Select your gender" else null,
            location = if (s.governorate == null) "Select your location" else null,
        )
        if (errors.any) {
            _state.update { it.copy(errors = errors) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(saving = true, errors = ProfileErrors()) }
            val profile = DonorProfile(s.bloodGroup, s.birthDate, s.gender, s.governorate, s.available)
            donors.updateProfile(profile).fold(
                onSuccess = { _state.update { it.copy(saving = false, message = "Profile updated") } },
                onFailure = { e ->
                    if (e === DonError.SessionExpired) auth.logout()
                    else _state.update { it.copy(saving = false, message = e.toUserMessage()) }
                },
            )
        }
    }
}

@Composable
fun ProfileRoute(session: Session) {
    val container = LocalContext.current.appContainer()
    val vm: ProfileViewModel = viewModel(factory = viewModelFactory {
        initializer { ProfileViewModel(container.donorRepository, container.authRepository) }
    })
    val state by vm.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val ready = !state.loading && state.loadError == null
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val locate: () -> Unit = {
        vm.onLocating(true)
        scope.launch {
            val pos = context.currentLocation()
            if (pos == null) vm.onGpsFailed("Could not get your position. Turn on GPS and try again.")
            else vm.onGps(pos.first, pos.second)
        }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { granted ->
        if (granted.values.any { it }) locate()
        else vm.onGpsFailed("Location permission denied. You can still choose your governorate.")
    }

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            vm.messageShown()
        }
    }

    Scaffold(
        topBar = { BrandTopBar() },
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = { if (ready) SaveBar(saving = state.saving, onSave = vm::save) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        when {
            state.loading -> Box(Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Crimson)
            }
            state.loadError != null -> Column(
                Modifier.padding(padding).fillMaxSize().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
            ) {
                Banner(state.loadError!!)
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
                ProfileHero(name = session.fullName, state = state)

                FormCard {
                    SectionTitle("Blood group", "It decides which urgent requests you can answer.")
                    BloodGroupSelector(state.bloodGroup, vm::onBloodGroup, state.errors.bloodGroup)
                }

                FormCard {
                    SectionTitle("Personal information")
                    BirthDateField(state.birthDate, vm::onBirthDate, state.errors.birthDate)
                    DropdownField(
                        label = "Gender", valueText = state.gender?.label.orEmpty(),
                        options = Gender.entries, optionLabel = { it.label },
                        onSelect = vm::onGender, error = state.errors.gender,
                    )
                    DropdownField(
                        label = "Location", valueText = state.governorate?.name.orEmpty(),
                        options = Governorates.all, optionLabel = { it.name },
                        onSelect = vm::onGovernorate, error = state.errors.location,
                    )
                    SecondaryButton(
                        if (state.locating) "Locating..." else "Use my current location (GPS)",
                        onClick = {
                            if (!state.locating) permission.launch(
                                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
                            )
                        },
                    )
                }

                FormCard {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .toggleable(value = state.available, role = UiRole.Switch, onValueChange = vm::onAvailable),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Available to donate", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                if (state.available) "You will be matched with urgent requests for your blood group."
                                else "You won't be contacted until you turn this on.",
                                style = MaterialTheme.typography.bodySmall, color = Muted,
                            )
                        }
                        Switch(
                            checked = state.available, onCheckedChange = null,
                            colors = SwitchDefaults.colors(checkedTrackColor = Crimson, checkedThumbColor = Color.White),
                        )
                    }
                }
            }
        }
    }
}

/** Brand-coloured summary: blood group badge, greeting and how complete the profile is. */
@Composable
private fun ProfileHero(name: String, state: ProfileUiState) {
    val done = listOf(state.bloodGroup, state.birthDate, state.gender, state.governorate).count { it != null }
    Column(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(BrandGradient)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Box(
                Modifier.size(64.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(state.bloodGroup?.label ?: "?", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 24.sp)
            }
            Column {
                Text("Hello,", color = Color.White.copy(alpha = 0.85f))
                Text(
                    name, color = Color.White, style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            LinearProgressIndicator(
                progress = { done / 4f },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                color = Color.White,
                trackColor = Color.White.copy(alpha = 0.3f),
            )
            Text(
                if (done == 4) "Your profile is complete. You can be matched with urgent requests."
                else "$done of 4 details filled in. Finish your profile to be matched with urgent requests.",
                color = Color.White.copy(alpha = 0.92f), style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

/** Always-visible save button so the donor never has to scroll to find it. */
@Composable
private fun SaveBar(saving: Boolean, onSave: () -> Unit) {
    Surface(color = Color.White, shadowElevation = 12.dp) {
        Box(Modifier.navigationBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp)) {
            PrimaryButton("Save changes", onSave, loading = saving)
        }
    }
}
