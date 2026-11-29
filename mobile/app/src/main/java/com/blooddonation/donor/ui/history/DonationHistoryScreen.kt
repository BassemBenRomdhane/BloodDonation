package com.blooddonation.donor.ui.history

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.blooddonation.donor.R
import com.blooddonation.donor.appContainer
import com.blooddonation.donor.data.local.LocalStore
import com.blooddonation.donor.data.model.DonError
import com.blooddonation.donor.data.model.DonationRecord
import com.blooddonation.donor.data.model.Session
import com.blooddonation.donor.data.repository.AuthRepository
import com.blooddonation.donor.data.repository.DonationHistoryRepository
import com.blooddonation.donor.ui.components.BrandTopBar
import com.blooddonation.donor.ui.components.Banner
import com.blooddonation.donor.ui.components.FormCard
import com.blooddonation.donor.ui.components.InfoRow
import com.blooddonation.donor.ui.components.SectionTitle
import com.blooddonation.donor.ui.theme.Blush
import com.blooddonation.donor.ui.theme.Crimson
import com.blooddonation.donor.ui.theme.DarkCrimson
import com.blooddonation.donor.ui.theme.Muted
import com.blooddonation.donor.ui.toUserMessage
import com.blooddonation.donor.util.DonationHistory
import com.blooddonation.donor.util.DonationRules
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

data class HistoryUiState(
    val loading: Boolean = true,
    val items: List<DonationRecord> = emptyList(),
    val error: String? = null,
    val waitingDays: Int = DonationRules.DEFAULT_WAITING_DAYS,
) {
    val last: LocalDate? get() = DonationHistory.latestDate(items)
    val nextEligible: LocalDate? get() = DonationRules.nextEligibleDate(last, waitingDays)
    val eligible: Boolean get() = DonationHistory.isEligible(last, waitingDays)
}

/** Loads the donations confirmed by hospitals; the waiting period comes from the donor's own setting (DataStore). */
class DonationHistoryViewModel(
    email: String,
    private val repository: DonationHistoryRepository,
    private val auth: AuthRepository,
    store: LocalStore,
) : ViewModel() {
    private val _state = MutableStateFlow(HistoryUiState())
    val state: StateFlow<HistoryUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            store.waitingDays(email).collect { days -> _state.update { it.copy(waitingDays = days) } }
        }
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            repository.list().fold(
                onSuccess = { items -> _state.update { it.copy(loading = false, items = items) } },
                onFailure = { e ->
                    if (e === DonError.SessionExpired) auth.logout()
                    else _state.update { it.copy(loading = false, error = e.toUserMessage()) }
                },
            )
        }
    }
}

// Built on each call so it always follows the language chosen in the app.
private fun formatDate(date: LocalDate): String = DateTimeFormatter.ofPattern("d MMM yyyy").format(date)

@Composable
fun DonationHistoryRoute(session: Session) {
    val container = LocalContext.current.appContainer()
    val vm: DonationHistoryViewModel = viewModel(
        key = "history-${session.email}",
        factory = viewModelFactory {
            initializer {
                DonationHistoryViewModel(
                    session.email, container.donationHistoryRepository, container.authRepository, container.localStore,
                )
            }
        },
    )
    val state by vm.state.collectAsStateWithLifecycle()

    Scaffold(topBar = { BrandTopBar() }, containerColor = MaterialTheme.colorScheme.background) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item("header") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            stringResource(R.string.history_title),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        Text(
                            stringResource(R.string.history_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = Muted,
                        )
                    }
                    TextButton(onClick = vm::refresh, enabled = !state.loading) {
                        Text(
                            stringResource(if (state.loading) R.string.action_updating else R.string.action_refresh),
                            color = Crimson,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
            item("summary") { SummaryCard(state) }
            if (state.error != null) item("error") { Banner(state.error.orEmpty()) }
            if (state.loading && state.items.isEmpty()) {
                item("loading") {
                    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = Crimson)
                    }
                }
            } else if (state.items.isEmpty() && state.error == null) {
                item("empty") {
                    FormCard {
                        SectionTitle(
                            stringResource(R.string.history_empty_title),
                            stringResource(R.string.history_empty_text),
                        )
                    }
                }
            }
            items(state.items, key = { it.id }) { donation -> DonationCard(donation) }
        }
    }
}

@Composable
private fun SummaryCard(state: HistoryUiState) {
    FormCard {
        val last = state.last
        InfoRow(
            stringResource(R.string.history_last),
            if (last != null) formatDate(last) else stringResource(R.string.history_none_yet),
        )
        val next = state.nextEligible
        val nextText = if (next == null || state.eligible) {
            stringResource(R.string.history_can_donate_now)
        } else {
            "${formatDate(next)} (${stringResource(R.string.history_in_days, DonationRules.daysUntil(next))})"
        }
        InfoRow(stringResource(R.string.history_next), nextText)
    }
}

@Composable
private fun DonationCard(donation: DonationRecord) {
    FormCard {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(52.dp).clip(CircleShape).background(Blush),
                contentAlignment = Alignment.Center,
            ) {
                Text(donation.bloodGroup.label, fontWeight = FontWeight.ExtraBold, color = DarkCrimson)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(donation.hospitalName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                if (donation.hospitalAddress.isNotBlank()) {
                    Text(donation.hospitalAddress, style = MaterialTheme.typography.bodySmall, color = Muted)
                }
                Text(formatDate(donation.date), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
