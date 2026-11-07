package com.blooddonation.donor.ui.donations

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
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
import com.blooddonation.donor.data.local.Donation
import com.blooddonation.donor.data.local.LocalStore
import com.blooddonation.donor.data.model.Session
import com.blooddonation.donor.reminder.ReminderCoordinator
import com.blooddonation.donor.ui.components.*
import com.blooddonation.donor.ui.theme.*
import com.blooddonation.donor.util.Badges
import com.blooddonation.donor.util.DonationRules
import com.blooddonation.donor.util.DonorBadge
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

data class DonationsUiState(
    val donations: List<Donation> = emptyList(),
    val waitingDays: Int = DonationRules.DEFAULT_WAITING_DAYS,
    val reminderEnabled: Boolean = false,
) {
    /** Donations are sorted newest first. */
    val last: LocalDate?
        get() = donations.firstOrNull()?.let { runCatching { LocalDate.parse(it.date) }.getOrNull() }
    val nextEligible: LocalDate? get() = DonationRules.nextEligibleDate(last, waitingDays)
}

class DonationsViewModel(
    private val email: String,
    private val store: LocalStore,
    private val reminders: ReminderCoordinator,
) : ViewModel() {

    val state: StateFlow<DonationsUiState> = combine(
        store.donations(email), store.waitingDays(email), store.reminderEnabled(email),
    ) { donations, days, reminder -> DonationsUiState(donations, days, reminder) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DonationsUiState())

    /** Returns an error message, or null when the donation was added. */
    fun add(date: LocalDate?, place: String, note: String): String? {
        val existing = state.value.donations.mapNotNull { runCatching { LocalDate.parse(it.date) }.getOrNull() }
        val error = DonationRules.validateDonationDate(date, existing)
        if (error != null || date == null) return error ?: "Select the donation date"
        viewModelScope.launch {
            store.addDonation(email, Donation(System.currentTimeMillis(), date.toString(), place.trim(), note.trim()))
            reminders.sync(email)
        }
        return null
    }

    fun delete(id: Long) {
        viewModelScope.launch {
            store.deleteDonation(email, id)
            reminders.sync(email)
        }
    }

    fun setWaitingDays(days: Int) {
        viewModelScope.launch {
            store.setWaitingDays(email, days)
            reminders.sync(email)
        }
    }

    fun setReminder(enabled: Boolean) {
        viewModelScope.launch {
            store.setReminderEnabled(email, enabled)
            reminders.sync(email)
        }
    }
}

private val DateFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM yyyy")

@Composable
fun DonationsRoute(session: Session) {
    val context = LocalContext.current
    val container = context.appContainer()
    val vm: DonationsViewModel = viewModel(factory = viewModelFactory {
        initializer { DonationsViewModel(session.email, container.localStore, container.reminders) }
    })
    val state by vm.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var showAdd by remember { mutableStateOf(false) }
    var toDelete by remember { mutableStateOf<Donation?>(null) }

    // Android 13+ asks the donor before notifications can be shown.
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) vm.setReminder(true)
        else scope.launch { snackbar.showSnackbar("Notifications are blocked for this app. Allow them in your phone settings.") }
    }
    val onReminderToggle: (Boolean) -> Unit = { on ->
        val needsPermission = on && Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        if (needsPermission) permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) else vm.setReminder(on)
    }

    Scaffold(
        topBar = { BrandTopBar() },
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAdd = true },
                containerColor = Crimson,
                contentColor = Color.White,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Add donation", fontWeight = FontWeight.Bold) },
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("My donations", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold)

            SummaryCard(state)
            NextDonationCard(state)
            ReminderCard(state, onReminderToggle, vm::setWaitingDays)
            BadgesCard(state.donations.size)
            HistoryCard(state.donations, onDelete = { toDelete = it })

            Spacer(Modifier.height(72.dp)) // room for the floating button
        }
    }

    if (showAdd) {
        AddDonationDialog(onDismiss = { showAdd = false }, onAdd = vm::add)
    }

    toDelete?.let { donation ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            containerColor = Color.White,
            title = { Text("Delete this donation?") },
            text = { Text("The donation of ${LocalDate.parse(donation.date).format(DateFormat)} will be removed from your log.") },
            confirmButton = {
                TextButton(onClick = { vm.delete(donation.id); toDelete = null }) {
                    Text("Delete", color = DarkCrimson, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text("Cancel", color = Muted) } },
        )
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
        Text(if (count == 1) "donation logged" else "donations logged", color = Color.White.copy(alpha = 0.9f))
        Text(
            if (count == 0) "Each donation can help up to 3 people."
            else "Up to ${count * 3} people helped. Thank you!",
            color = Color.White, fontWeight = FontWeight.SemiBold,
        )
        Badges.nextTarget(count)?.let {
            Text(
                "$it more ${if (it == 1) "donation" else "donations"} for your next badge",
                color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun NextDonationCard(state: DonationsUiState) {
    FormCard {
        SectionTitle("Next donation")
        val next = state.nextEligible
        when {
            next == null -> Text("Log your first donation to see when you can donate again.", color = Muted)
            !next.isAfter(LocalDate.now()) -> Banner("You can donate again now.", BannerKind.Success)
            else -> {
                val days = DonationRules.daysUntil(next)
                InfoRow("You can donate again on", next.format(DateFormat))
                Text(
                    "In $days ${if (days == 1L) "day" else "days"}",
                    color = Crimson, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium,
                )
            }
        }
        Text(
            "Waiting period: ${state.waitingDays} days. The rule depends on your blood donation centre: confirm it with them.",
            style = MaterialTheme.typography.bodySmall, color = Muted,
        )
    }
}

@Composable
private fun ReminderCard(state: DonationsUiState, onToggle: (Boolean) -> Unit, onDays: (Int) -> Unit) {
    FormCard {
        SectionTitle("Reminder")
        Row(
            Modifier
                .fillMaxWidth()
                .toggleable(value = state.reminderEnabled, role = UiRole.Switch, onValueChange = onToggle),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Remind me when I can donate again", fontWeight = FontWeight.SemiBold)
                Text(
                    "A notification at 9:00 on the day your waiting period ends.",
                    style = MaterialTheme.typography.bodySmall, color = Muted,
                )
            }
            Switch(
                checked = state.reminderEnabled, onCheckedChange = null,
                colors = SwitchDefaults.colors(checkedTrackColor = Crimson, checkedThumbColor = Color.White),
            )
        }
        Text("Waiting period (days)", fontWeight = FontWeight.SemiBold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DonationRules.WAITING_OPTIONS.forEach { days ->
                FilterChip(
                    selected = days == state.waitingDays,
                    onClick = { onDays(days) },
                    label = { Text("$days") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Blush, selectedLabelColor = Crimson,
                    ),
                )
            }
        }
    }
}

@Composable
private fun BadgesCard(count: Int) {
    val badges = Badges.forCount(count)
    FormCard {
        SectionTitle("Badges", "${badges.count { it.earned }} of ${badges.size} earned")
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
                contentDescription = if (badge.earned) "Earned" else "Locked",
                tint = if (badge.earned) Color.White else Muted,
            )
        }
        Text(badge.title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
        Text(
            if (badge.earned) "Earned" else "${badge.required} donations",
            style = MaterialTheme.typography.labelSmall, color = Muted, textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun HistoryCard(donations: List<Donation>, onDelete: (Donation) -> Unit) {
    FormCard {
        SectionTitle("History")
        if (donations.isEmpty()) {
            Text("No donation logged yet. Tap \"Add donation\" after you donate.", color = Muted)
        }
        donations.forEach { d ->
            Surface(
                color = Blush, shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, Border), modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    Modifier.padding(start = 14.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(LocalDate.parse(d.date).format(DateFormat), fontWeight = FontWeight.Bold)
                        Text(
                            d.place.ifBlank { "Place not specified" },
                            style = MaterialTheme.typography.bodySmall, color = Muted,
                        )
                        if (d.note.isNotBlank()) Text(d.note, style = MaterialTheme.typography.bodySmall)
                    }
                    IconButton(onClick = { onDelete(d) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete donation", tint = DarkCrimson)
                    }
                }
            }
        }
    }
}

@Composable
private fun AddDonationDialog(onDismiss: () -> Unit, onAdd: (LocalDate?, String, String) -> String?) {
    var date by remember { mutableStateOf<LocalDate?>(LocalDate.now()) }
    var place by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = { Text("Add a donation") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DateField("Donation date", date, { date = it; error = null }, error)
                AppTextField(place, { place = it }, "Place (optional)")
                AppTextField(note, { note = it }, "Note (optional)", imeAction = ImeAction.Done)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val message = onAdd(date, place, note)
                if (message == null) onDismiss() else error = message
            }) { Text("Add", color = Crimson, fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = Muted) } },
    )
}
