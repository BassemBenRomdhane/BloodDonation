package com.blooddonation.donor.ui.card

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.blooddonation.donor.R
import com.blooddonation.donor.appContainer
import com.blooddonation.donor.data.local.CardInfo
import com.blooddonation.donor.data.local.LocalStore
import com.blooddonation.donor.data.model.Session
import com.blooddonation.donor.data.repository.AccountRepository
import com.blooddonation.donor.data.repository.DonorRepository
import com.blooddonation.donor.ui.components.Banner
import com.blooddonation.donor.ui.components.InfoRow
import com.blooddonation.donor.ui.components.PrimaryButton
import com.blooddonation.donor.ui.theme.BrandGradient
import com.blooddonation.donor.ui.theme.Crimson
import com.blooddonation.donor.ui.theme.Muted
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CardUiState(val card: CardInfo? = null, val offline: Boolean = false)

class EmergencyCardViewModel(
    private val email: String,
    private val donors: DonorRepository,
    private val accounts: AccountRepository,
    private val local: LocalStore,
) : ViewModel() {
    private val _state = MutableStateFlow(CardUiState())
    val state: StateFlow<CardUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            // Show the saved copy at once, then refresh it from the server.
            _state.update { it.copy(card = local.card(email).first()) }
            val profile = donors.getProfile().getOrNull()
            val account = accounts.getAccount().getOrNull()
            if (profile != null && account != null) {
                val info = CardInfo(account.fullName, profile.bloodGroup?.label, account.phone)
                local.saveCard(email, info)
                _state.update { it.copy(card = info, offline = false) }
            } else {
                _state.update { it.copy(offline = true) }
            }
        }
    }
}

/** Full-screen card with the blood group in large letters, to show to medical staff. */
@Composable
fun EmergencyCardDialog(session: Session, onDismiss: () -> Unit) {
    val container = LocalContext.current.appContainer()
    val vm: EmergencyCardViewModel = viewModel(factory = viewModelFactory {
        initializer {
            EmergencyCardViewModel(session.email, container.donorRepository, container.accountRepository, container.localStore)
        }
    })
    val state by vm.state.collectAsStateWithLifecycle()
    val card = state.card ?: CardInfo(name = session.fullName)

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = Color.White) {
            Column(
                Modifier.fillMaxSize().padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Image(
                    painter = painterResource(R.drawable.logo_full),
                    contentDescription = stringResource(R.string.app_name),
                    modifier = Modifier.height(100.dp),
                    contentScale = ContentScale.Fit,
                )
                Text(
                    stringResource(R.string.g1_card_title), color = Crimson, fontWeight = FontWeight.ExtraBold,
                    style = MaterialTheme.typography.titleMedium, letterSpacing = 2.sp,
                )
                Box(
                    Modifier.size(190.dp).clip(CircleShape).background(BrandGradient),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(card.bloodGroup ?: "?", color = Color.White, fontSize = 72.sp, fontWeight = FontWeight.ExtraBold)
                }
                Text(
                    card.name, style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                )
                if (card.phone.isNotBlank()) InfoRow(stringResource(R.string.g1_card_phone), card.phone)
                if (card.bloodGroup == null) Banner(stringResource(R.string.g1_card_no_group))
                Spacer(Modifier.weight(1f))
                Text(
                    stringResource(if (state.offline) R.string.g1_card_offline else R.string.g1_card_show),
                    color = Muted, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center,
                )
                PrimaryButton(stringResource(R.string.action_close), onDismiss)
            }
        }
    }
}
