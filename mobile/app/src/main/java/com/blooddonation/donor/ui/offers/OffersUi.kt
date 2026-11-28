package com.blooddonation.donor.ui.offers

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.blooddonation.donor.R
import com.blooddonation.donor.data.model.DonError
import com.blooddonation.donor.data.model.Offer
import com.blooddonation.donor.data.repository.AuthRepository
import com.blooddonation.donor.data.repository.OffersRepository
import com.blooddonation.donor.ui.theme.Crimson
import com.blooddonation.donor.ui.theme.Muted
import com.blooddonation.donor.ui.toUserMessage
import com.blooddonation.donor.util.AppStrings
import com.blooddonation.donor.util.RequestRules
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OffersUiState(
    val offers: List<Offer> = emptyList(),
    /** Offers the donor chose to answer later (hidden until the app is restarted). */
    val later: Set<Long> = emptySet(),
    val busy: Boolean = false,
    val message: String? = null,
) {
    /** The request the donor is asked about right now. */
    val current: Offer? get() = offers.firstOrNull { it.id !in later }
}

/** One instance per logged-in donor. [notify] is called once for every new offer (phone notification). */
class OffersViewModel(
    private val offers: OffersRepository,
    private val auth: AuthRepository,
    private val notify: (Offer) -> Unit,
) : ViewModel() {
    private val _state = MutableStateFlow(OffersUiState())
    val state: StateFlow<OffersUiState> = _state.asStateFlow()

    private val notified = mutableSetOf<Long>()

    suspend fun refresh() {
        offers.pending().fold(
            onSuccess = { list ->
                list.filter { notified.add(it.id) }.forEach(notify)
                _state.update { it.copy(offers = list) }
            },
            // A network error is not worth a message: the next check is only 10 seconds away.
            onFailure = { e -> if (e === DonError.SessionExpired) auth.logout() },
        )
    }

    fun later(id: Long) = _state.update { it.copy(later = it.later + id) }
    fun messageShown() = _state.update { it.copy(message = null) }

    fun answer(offer: Offer, accept: Boolean) {
        if (_state.value.busy) return
        viewModelScope.launch {
            _state.update { it.copy(busy = true) }
            val result = if (accept) offers.accept(offer.id) else offers.decline(offer.id)
            result.fold(
                onSuccess = {
                    _state.update {
                        it.copy(
                            busy = false, offers = it.offers.filter { o -> o.id != offer.id },
                            message = AppStrings.get(
                                if (accept) R.string.g3_offer_accepted_msg else R.string.g3_offer_declined_msg,
                            ),
                        )
                    }
                },
                onFailure = { e ->
                    if (e === DonError.SessionExpired) auth.logout()
                    else {
                        _state.update { it.copy(busy = false, message = e.toUserMessage()) }
                        refresh() // drop an offer that was answered or closed in the meantime
                    }
                },
            )
        }
    }
}

/** The pop-up asking the donor to accept or decline. Tapping outside it means "answer later". */
@Composable
fun OfferPrompt(vm: OffersViewModel) {
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    // Android 13+ needs the donor's permission before a notification can be shown.
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
    LaunchedEffect(state.message) {
        state.message?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            vm.messageShown()
        }
    }

    val offer = state.current ?: return
    AlertDialog(
        onDismissRequest = { vm.later(offer.id) },
        title = { Text(stringResource(R.string.g3_offer_title), fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(offer.hospitalName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                val units = when (offer.unitsNeeded) {
                    1 -> stringResource(R.string.g3_offer_units_one, offer.bloodGroup.label)
                    2 -> stringResource(R.string.g3_offer_units_two, offer.bloodGroup.label)
                    else -> stringResource(R.string.g3_offer_units_other, offer.unitsNeeded, offer.bloodGroup.label)
                }
                Text(
                    stringResource(R.string.g3_offer_summary, units, offer.urgency.label),
                    color = Crimson, fontWeight = FontWeight.SemiBold,
                )
                if (offer.hospitalAddress.isNotBlank()) Text(offer.hospitalAddress)
                offer.distanceKm?.let { Text(stringResource(R.string.g3_offer_distance, it.toString()), color = Muted) }
                offer.neededBy?.let { Text(stringResource(R.string.g3_offer_needed_by, RequestRules.dueLabel(it)), color = Muted) }
                offer.notes?.let { Text(it) }
                offer.hospitalPhone?.let { Text(stringResource(R.string.g3_offer_phone, it), color = Muted) }
                Text(stringResource(R.string.g3_offer_hint), color = Muted, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(
                onClick = { vm.answer(offer, accept = true) }, enabled = !state.busy,
                colors = ButtonDefaults.buttonColors(containerColor = Crimson, contentColor = Color.White),
            ) { Text(stringResource(R.string.g3_offer_accept)) }
        },
        dismissButton = {
            TextButton(onClick = { vm.answer(offer, accept = false) }, enabled = !state.busy) { Text(stringResource(R.string.g3_offer_decline), color = Muted) }
        },
    )
}