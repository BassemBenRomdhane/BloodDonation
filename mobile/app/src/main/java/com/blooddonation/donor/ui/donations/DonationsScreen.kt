package com.blooddonation.donor.ui.donations

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.annotation.PluralsRes
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.blooddonation.donor.R
import androidx.compose.ui.semantics.Role as UiRole
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.blooddonation.donor.appContainer
import com.blooddonation.donor.data.local.LocalStore
import com.blooddonation.donor.data.model.DonError
import com.blooddonation.donor.data.model.DonationRecord
import com.blooddonation.donor.data.model.Gender
import com.blooddonation.donor.data.model.Session
import com.blooddonation.donor.data.repository.AuthRepository
import com.blooddonation.donor.data.repository.DonationHistoryRepository
import com.blooddonation.donor.data.repository.DonorRepository
import com.blooddonation.donor.ui.toUserMessage
import com.blooddonation.donor.util.DonationHistory
import com.blooddonation.donor.reminder.ReminderCoordinator
import com.blooddonation.donor.ui.components.*
import com.blooddonation.donor.ui.theme.*
import com.blooddonation.donor.util.Badges
import com.blooddonation.donor.util.DonationRules
import com.blooddonation.donor.util.DonorBadge
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

data class DonationsUiState(
    val loading: Boolean = true,
    val error: String? = null,
    /** Donations confirmed by hospital staff (read from the server), newest first. */
    val donations: List<DonationRecord> = emptyList(),
    val gender: Gender? = null,
    val reminderEnabled: Boolean = false,
) {
    val waitingDays: Int get() = DonationRules.waitingDaysFor(gender)
    val last: LocalDate? get() = DonationHistory.latestDate(donations)
    val nextEligible: LocalDate? get() = DonationRules.nextEligibleDate(last, waitingDays)
}

/** The donor cannot add or delete donations: only a hospital confirms them, and they are loaded from the server. */
class DonationsViewModel(
    private val email: String,
    private val history: DonationHistoryRepository,
    private val donors: DonorRepository,
    private val auth: AuthRepository,
    private val store: LocalStore,
    private val reminders: ReminderCoordinator,
) : ViewModel() {
    private val _state = MutableStateFlow(DonationsUiState())
    val state: StateFlow<DonationsUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            store.reminderEnabled(email).collect { on -> _state.update { it.copy(reminderEnabled = on) } }
        }
    }

    fun refresh() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            donors.getProfile().onSuccess { p -> _state.update { it.copy(gender = p.gender) } }
            history.list().fold(
                onSuccess = { items ->
                    _state.update { it.copy(loading = false, donations = items) }
                    // keep the reminder in line with the server data
                    store.setLastDonation(email, DonationHistory.latestDate(items)?.toString())
                    store.setWaitingDays(email, _state.value.waitingDays)
                    reminders.sync(email)
                },
                onFailure = { e ->
                    if (e === DonError.SessionExpired) auth.logout()
                    else _state.update { it.copy(loading = false, error = e.toUserMessage()) }
                },
            )
        }
    }

    fun setReminder(enabled: Boolean) {
        viewModelScope.launch {
            store.setReminderEnabled(email, enabled)
            reminders.sync(email)
        }
    }
}

// Built on each call so it follows the language chosen in the app.
private fun dayFormat(): DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM yyyy")

/** Plural text; the number is always passed as the first format argument. */
@Composable
private fun quantity(@PluralsRes id: Int, n: Int): String = LocalContext.current.resources.getQuantityString(id, n, n)

@Composable
fun DonationsRoute(session: Session) {
    val context = LocalContext.current
    val container = context.appContainer()
    val vm: DonationsViewModel = viewModel(factory = viewModelFactory {
        initializer {
            DonationsViewModel(
                session.email, container.donationHistoryRepository, container.donorRepository,
                container.authRepository, container.localStore, container.reminders,
            )
        }
    })
    val state by vm.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    // Reload every time the tab is shown: a hospital may have confirmed a donation in the meantime.
    LaunchedEffect(Unit) { vm.refresh() }

    val notificationsBlocked = stringResource(R.string.g1_don_notif_blocked)

    // Android 13+ asks the donor before notifications can be shown.
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) vm.setReminder(true)
        else scope.launch { snackbar.showSnackbar(notificationsBlocked) }
    }
    val onReminderToggle: (Boolean) -> Unit = { on ->
        val needsPermission = on && Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        if (needsPermission) permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) else vm.setReminder(on)
    }

    Scaffold(
        topBar = { BrandTopBar() },
        snackbarHost = { SnackbarHost(snackbar) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        // A real lazy list: only the rows on screen are composed, however long the history gets.
        var query by rememberSaveable { mutableStateOf("") }
        var newestFirst by rememberSaveable { mutableStateOf(true) }
        val shown = remember(state.donations, query, newestFirst) {
            val filtered = state.donations.filter {
                query.isBlank() || it.hospitalName.contains(query.trim(), ignoreCase = true) ||
                    it.hospitalAddress.contains(query.trim(), ignoreCase = true)
            }
            if (newestFirst) filtered else filtered.reversed() // donations arrive newest first
        }

        LazyColumn(
            Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item("title") {
                Text(stringResource(R.string.g1_don_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold)
            }
            item("summary") { SummaryCard(state) }
            item("next") { NextDonationCard(state) }
            item("reminder") { ReminderCard(state, onReminderToggle) }
            item("badges") { BadgesCard(state.donations.size) }
            item("historyHeader") {
                HistoryHeader(
                    total = state.donations.size,
                    query = query, onQuery = { query = it },
                    newestFirst = newestFirst, onSort = { newestFirst = it },
                )
            }
            if (state.loading) {
                item("loading") {
                    Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = Crimson)
                    }
                }
            }
            state.error?.let { msg ->
                item("error") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Banner(msg)
                        TextButton(onClick = vm::refresh) { Text(stringResource(R.string.g1_retry), color = Crimson, fontWeight = FontWeight.Bold) }
                    }
                }
            }
            if (!state.loading && state.error == null && state.donations.isEmpty()) {
                item("empty") {
                    Text(stringResource(R.string.g1_don_empty), color = Muted)
                }
            } else if (shown.isEmpty()) {
                item("noMatch") { Text(stringResource(R.string.g1_don_no_match, query), color = Muted) }
            }
            items(shown, key = { it.id }) { d -> DonationRow(d) }

            item("space") { Spacer(Modifier.height(72.dp)) } // room for the floating button
        }
    }
}

@Composable
private fun SummaryCard(state: DonationsUiState) {
    val count = state.donations.size
    Column(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(BrandGradient)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text("$count", color = Color.White, fontSize = 48.sp, fontWeight = FontWeight.ExtraBold)
        Text(quantity(R.plurals.g1_don_confirmed, count), color = Color.White.copy(alpha = 0.9f))
        Text(
            if (count == 0) stringResource(R.string.g1_don_help_none)
            else stringResource(R.string.g1_don_help_people, count * 3),
            color = Color.White, fontWeight = FontWeight.SemiBold,
        )
        Badges.nextTarget(count)?.let {
            Text(
                quantity(R.plurals.g1_don_next_badge, it),
                color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun NextDonationCard(state: DonationsUiState) {
    FormCard {
        SectionTitle(stringResource(R.string.g1_don_next_title))
        val next = state.nextEligible
        when {
            next == null -> Text(stringResource(R.string.g1_don_next_none), color = Muted)
            !next.isAfter(LocalDate.now()) -> Banner(stringResource(R.string.g1_don_can_now), BannerKind.Success)
            else -> {
                val days = DonationRules.daysUntil(next)
                InfoRow(stringResource(R.string.g1_don_can_on), next.format(dayFormat()))
                Text(
                    quantity(R.plurals.g1_don_in_days, days.toInt()),
                    color = Crimson, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium,
                )
            }
        }
        Text(
            stringResource(
                when (state.gender) {
                    null -> R.string.g1_don_wait_unknown
                    Gender.MALE -> R.string.g1_don_wait_men
                    Gender.FEMALE -> R.string.g1_don_wait_women
                },
                state.waitingDays / 7,
            ),
            style = MaterialTheme.typography.bodySmall, color = Muted,
        )
    }
}

@Composable
private fun ReminderCard(state: DonationsUiState, onToggle: (Boolean) -> Unit) {
    FormCard {
        SectionTitle(stringResource(R.string.g1_don_reminder_title))
        Row(
            Modifier
                .fillMaxWidth()
                .toggleable(value = state.reminderEnabled, role = UiRole.Switch, onValueChange = onToggle),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(stringResource(R.string.g1_don_reminder_label), fontWeight = FontWeight.SemiBold)
                Text(
                    stringResource(R.string.g1_don_reminder_hint),
                    style = MaterialTheme.typography.bodySmall, color = Muted,
                )
            }
            Switch(
                checked = state.reminderEnabled, onCheckedChange = null,
                colors = SwitchDefaults.colors(checkedTrackColor = Crimson, checkedThumbColor = Color.White),
            )
        }
    }
}

@Composable
private fun BadgesCard(count: Int) {
    val badges = Badges.forCount(count)
    FormCard {
        SectionTitle(stringResource(R.string.g1_don_badges_title), stringResource(R.string.g1_don_badges_count, badges.count { it.earned }, badges.size))
        badges.chunked(3).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { BadgeItem(it, Modifier.weight(1f)) }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun BadgeItem(badge: DonorBadge, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            Modifier
                .size(60.dp)
                .then(if (badge.earned) Modifier.background(BrandGradient, CircleShape) else Modifier.background(Color(0xFFE9EAF0), CircleShape)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                if (badge.earned) Icons.Default.Star else Icons.Default.Lock,
                contentDescription = stringResource(if (badge.earned) R.string.g1_don_badge_earned else R.string.g1_don_badge_locked),
                tint = if (badge.earned) Color.White else Muted,
            )
        }
        Text(badge.title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
        Text(
            if (badge.earned) stringResource(R.string.g1_don_badge_earned) else quantity(R.plurals.g1_don_badge_needs, badge.required),
            style = MaterialTheme.typography.labelSmall, color = Muted, textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun HistoryHeader(
    total: Int,
    query: String,
    onQuery: (String) -> Unit,
    newestFirst: Boolean,
    onSort: (Boolean) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionTitle(stringResource(R.string.g1_don_history_title), if (total == 0) null else quantity(R.plurals.g1_don_count, total))
        if (total > 1) {
            AppTextField(query, onQuery, stringResource(R.string.g1_don_search), imeAction = ImeAction.Search)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = newestFirst, onClick = { onSort(true) }, label = { Text(stringResource(R.string.g1_don_newest)) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Blush, selectedLabelColor = Crimson),
                )
                FilterChip(
                    selected = !newestFirst, onClick = { onSort(false) }, label = { Text(stringResource(R.string.g1_don_oldest)) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Blush, selectedLabelColor = Crimson),
                )
            }
        }
    }
}

@Composable
private fun DonationRow(d: DonationRecord) {
    Surface(
        color = Blush, shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, Border), modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(d.date.format(dayFormat()), fontWeight = FontWeight.Bold)
                Text(d.hospitalName, fontWeight = FontWeight.SemiBold)
                if (d.hospitalAddress.isNotBlank()) {
                    Text(d.hospitalAddress, style = MaterialTheme.typography.bodySmall, color = Muted)
                }
            }
            Text(d.bloodGroup.label, color = Crimson, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
        }
    }
}
