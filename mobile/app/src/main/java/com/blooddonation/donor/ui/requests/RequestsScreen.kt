package com.blooddonation.donor.ui.requests

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.blooddonation.donor.data.local.LocalStore
import com.blooddonation.donor.data.model.BloodGroup
import com.blooddonation.donor.data.model.BloodRequest
import com.blooddonation.donor.data.model.DonError
import com.blooddonation.donor.data.model.Urgency
import com.blooddonation.donor.data.repository.AuthRepository
import com.blooddonation.donor.data.repository.RequestsRepository
import com.blooddonation.donor.ui.components.*
import com.blooddonation.donor.ui.navigation.ROUTE_PROFILE
import com.blooddonation.donor.ui.theme.*
import com.blooddonation.donor.ui.toUserMessage
import com.blooddonation.donor.util.RequestRules
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RequestsUiState(
    /** True once the list has been loaded successfully at least once. */
    val loaded: Boolean = false,
    val refreshing: Boolean = false,
    val error: String? = null,
    val items: List<BloodRequest> = emptyList(),
    /** What the server matched on (null = the donor has not saved it in the profile yet). */
    val donorBloodGroup: BloodGroup? = null,
    val locationKnown: Boolean = false,
    /** Highest request id already looked at; null until the first load on this phone. */
    val lastSeenId: Long? = null,
    /** Requests with an id above this one get the "NEW" tag while the screen is open. */
    val highlightAfterId: Long = Long.MAX_VALUE,
    val onlyMine: Boolean = true,
    val nearestFirst: Boolean = false,
    val radiusKm: Int? = null,
) {
    /** Requests the donor can serve that were published since the last visit (shown as a badge). */
    val newCount: Int get() = RequestRules.countNew(items, lastSeenId)
    val matchingCount: Int get() = items.count { it.compatible }
    val visible: List<BloodRequest>
        get() = RequestRules.arrange(items, onlyMine && donorBloodGroup != null, radiusKm, nearestFirst)
}

/**
 * One instance per logged-in donor, shared by the tab bar (badge), Home (summary) and the Requests screen.
 * The list is loaded when the app comes to the foreground, then every minute while it stays open.
 */
class RequestsViewModel(
    private val email: String,
    private val requests: RequestsRepository,
    private val auth: AuthRepository,
    private val store: LocalStore,
) : ViewModel() {
    private val _state = MutableStateFlow(RequestsUiState())
    val state: StateFlow<RequestsUiState> = _state.asStateFlow()

    /** Number shown on the tab. */
    val badge: StateFlow<Int> = state.map { it.newCount }.stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    private var seenLoaded = false
    private var screenOpen = false
    private var job: Job? = null

    fun refresh() {
        if (job?.isActive == true) return
        job = viewModelScope.launch {
            if (!seenLoaded) {
                val stored = store.lastSeenRequestId(email).first()
                _state.update { it.copy(lastSeenId = stored) }
                seenLoaded = true
            }
            _state.update { it.copy(refreshing = true, error = null) }
            requests.list().fold(
                onSuccess = { result -> applyResult(result.items, result.donorBloodGroup, result.locationKnown) },
                onFailure = { e ->
                    if (e === DonError.SessionExpired) auth.logout()
                    else _state.update { it.copy(refreshing = false, error = e.toUserMessage()) }
                },
            )
        }
    }

    private suspend fun applyResult(items: List<BloodRequest>, group: BloodGroup?, located: Boolean) {
        val maxId = items.maxOfOrNull { it.id } ?: 0L
        val before = _state.value
        var seen = before.lastSeenId
        var highlight = before.highlightAfterId
        if (seen == null) {
            // First load on this phone: everything already published counts as seen.
            seen = maxId
            store.setLastSeenRequestId(email, maxId)
            if (screenOpen) highlight = maxId
        } else if (screenOpen && maxId > seen) {
            // The donor is looking at the list, so what just arrived is seen (it keeps its NEW tag until they leave).
            seen = maxId
            store.setLastSeenRequestId(email, maxId)
        }
        _state.update {
            it.copy(
                refreshing = false, loaded = true, items = items,
                donorBloodGroup = group, locationKnown = located,
                lastSeenId = seen, highlightAfterId = highlight,
            )
        }
    }

    /** The Requests screen became visible. */
    fun onOpened() {
        screenOpen = true
        val s = _state.value
        val seen = s.lastSeenId
        val maxId = s.items.maxOfOrNull { it.id }
        _state.update {
            it.copy(
                highlightAfterId = seen ?: Long.MAX_VALUE,
                lastSeenId = if (seen != null && maxId != null && maxId > seen) maxId else seen,
            )
        }
        if (seen != null && maxId != null && maxId > seen) {
            viewModelScope.launch { store.setLastSeenRequestId(email, maxId) }
        }
        refresh()
    }

    /** The Requests screen was left. */
    fun onClosed() {
        screenOpen = false
    }

    fun setOnlyMine(value: Boolean) = _state.update { it.copy(onlyMine = value) }
    fun setNearestFirst(value: Boolean) = _state.update { it.copy(nearestFirst = value) }
    fun setRadius(km: Int?) = _state.update { it.copy(radiusKm = km) }
}

@Composable
fun RequestsRoute(vm: RequestsViewModel, onNavigate: (String) -> Unit) {
    val context = LocalContext.current
    val state by vm.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    DisposableEffect(vm) {
        vm.onOpened()
        onDispose { vm.onClosed() }
    }

    fun startOrWarn(intent: Intent, failure: String) {
        runCatching { context.startActivity(intent) }
            .onFailure { scope.launch { snackbar.showSnackbar(failure) } }
    }

    val visible = state.visible

    Scaffold(
        topBar = { BrandTopBar() },
        snackbarHost = { SnackbarHost(snackbar) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            Column(
                Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Blood requests", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold)
                        Text(subtitle(state), style = MaterialTheme.typography.bodySmall, color = Muted)
                    }
                    TextButton(onClick = vm::refresh, enabled = !state.refreshing) {
                        Text(if (state.refreshing) "Updating…" else "Refresh", color = Crimson, fontWeight = FontWeight.SemiBold)
                    }
                }
                if (state.loaded) Filters(state, vm)
            }

            Box(Modifier.weight(1f).fillMaxWidth()) {
                when {
                    !state.loaded && state.error == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = Crimson)
                    }
                    !state.loaded -> Column(
                        Modifier.fillMaxSize().padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
                    ) {
                        Banner(state.error.orEmpty())
                        PrimaryButton("Retry", vm::refresh)
                    }
                    else -> LazyColumn(
                        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (state.error != null) item("error") { Banner(state.error.orEmpty()) }
                        if (state.donorBloodGroup == null || !state.locationKnown) item("hint") {
                            ProfileHint(state, onOpenProfile = { onNavigate(ROUTE_PROFILE) })
                        }
                        if (visible.isEmpty()) item("empty") { EmptyState(state) }
                        items(visible, key = { it.id }) { request ->
                            RequestCard(
                                request = request,
                                isNew = request.compatible && request.id > state.highlightAfterId,
                                onCall = { phone ->
                                    val number = phone.filter { it.isDigit() || it == '+' }
                                    startOrWarn(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number")), "No phone app found.")
                                },
                                onDirections = {
                                    val label = Uri.encode(request.hospitalName)
                                    val geo = "geo:0,0?q=${request.hospitalLatitude},${request.hospitalLongitude}($label)"
                                    startOrWarn(Intent(Intent.ACTION_VIEW, Uri.parse(geo)), "No maps app found.")
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun subtitle(state: RequestsUiState): String = when {
    !state.loaded -> "Checking for requests…"
    state.donorBloodGroup == null -> "Open requests from verified hospitals."
    state.onlyMine -> "Requests that your blood group (${state.donorBloodGroup.label}) can help with."
    else -> "All open requests. The ones your blood group cannot serve are marked."
}

@Composable
private fun Filters(state: RequestsUiState, vm: RequestsViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (state.donorBloodGroup != null) {
                Chip("For my blood group", state.onlyMine) { vm.setOnlyMine(true) }
                Chip("All groups", !state.onlyMine) { vm.setOnlyMine(false) }
            }
            Chip("Most urgent", !state.nearestFirst) { vm.setNearestFirst(false) }
            if (state.locationKnown) Chip("Nearest", state.nearestFirst) { vm.setNearestFirst(true) }
        }
        if (state.locationKnown) {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip("Any distance", state.radiusKm == null) { vm.setRadius(null) }
                RequestRules.RADII_KM.forEach { km -> Chip("$km km", state.radiusKm == km) { vm.setRadius(km) } }
            }
        }
    }
}

@Composable
private fun Chip(text: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(text) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = Crimson,
            selectedLabelColor = Color.White,
        ),
    )
}

@Composable
private fun ProfileHint(state: RequestsUiState, onOpenProfile: () -> Unit) {
    FormCard {
        val text = when {
            state.donorBloodGroup == null && !state.locationKnown ->
                "Add your blood group and location in your profile to see the requests you can help with and how far they are."
            state.donorBloodGroup == null ->
                "Add your blood group in your profile to see only the requests you can help with."
            else -> "Add your location in your profile to see how far each hospital is."
        }
        Text(text, style = MaterialTheme.typography.bodyMedium)
        SecondaryButton("Open my profile", onOpenProfile)
    }
}

@Composable
private fun EmptyState(state: RequestsUiState) {
    FormCard {
        val text = when {
            state.items.isEmpty() -> "There is no open blood request right now. New ones will appear here."
            state.radiusKm != null -> "No request within ${state.radiusKm} km. Try a larger distance."
            else -> "No open request matches your blood group right now. Choose \"All groups\" to see the others."
        }
        SectionTitle("Nothing to show", text)
    }
}

@Composable
private fun RequestCard(
    request: BloodRequest,
    isNew: Boolean,
    onCall: (String) -> Unit,
    onDirections: () -> Unit,
) {
    val critical = request.urgency == Urgency.CRITICAL
    FormCard {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.Top) {
            Box(
                Modifier.size(56.dp).clip(CircleShape).background(if (critical) Crimson else Blush),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    request.bloodGroup.label, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp,
                    color = if (critical) Color.White else DarkCrimson,
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    when (request.urgency) {
                        Urgency.CRITICAL -> Tag("CRITICAL", Crimson, Color.White)
                        Urgency.URGENT -> Tag("URGENT", ErrorBg, DarkCrimson)
                        Urgency.NORMAL -> Tag("NORMAL", Border, Muted)
                    }
                    if (isNew) Tag("NEW", SuccessBg, SuccessFg)
                }
                Text(request.hospitalName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                if (request.hospitalAddress.isNotBlank()) {
                    Text(request.hospitalAddress, style = MaterialTheme.typography.bodySmall, color = Muted)
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Box(Modifier.weight(1f)) { InfoRow("Units needed", request.unitsNeeded.toString()) }
            Box(Modifier.weight(1f)) { InfoRow("Needed by", RequestRules.dueText(request.neededBy)) }
            RequestRules.formatDistance(request.distanceKm)?.let { distance ->
                Box(Modifier.weight(1f)) { InfoRow("Distance", distance) }
            }
        }
        request.notes?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
        if (!request.compatible) {
            Text("Your blood group cannot serve this request.", style = MaterialTheme.typography.bodySmall, color = Muted)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            request.hospitalPhone?.let { phone -> SecondaryButton("Call", { onCall(phone) }, Modifier.weight(1f)) }
            SecondaryButton("Directions", onDirections, Modifier.weight(1f))
        }
    }
}

@Composable
private fun Tag(text: String, container: Color, content: Color) {
    Surface(color = container, shape = CircleShape) {
        Text(
            text, color = content, fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}
