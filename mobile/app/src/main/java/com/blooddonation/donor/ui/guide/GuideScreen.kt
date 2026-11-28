package com.blooddonation.donor.ui.guide

import androidx.compose.ui.res.stringResource
import com.blooddonation.donor.R
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.blooddonation.donor.appContainer
import com.blooddonation.donor.data.model.BloodGroup
import com.blooddonation.donor.data.model.DonError
import com.blooddonation.donor.data.repository.AuthRepository
import com.blooddonation.donor.data.repository.DonorRepository
import com.blooddonation.donor.ui.components.*
import com.blooddonation.donor.ui.theme.*
import com.blooddonation.donor.util.Compatibility
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class GuideUiState(val selected: BloodGroup? = null, val mine: BloodGroup? = null)

class GuideViewModel(
    private val donors: DonorRepository,
    private val auth: AuthRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(GuideUiState())
    val state: StateFlow<GuideUiState> = _state.asStateFlow()

    /** The guide works without a profile; if there is one, start on the donor's own group. */
    fun load() {
        viewModelScope.launch {
            donors.getProfile().fold(
                onSuccess = { p -> _state.update { it.copy(mine = p.bloodGroup, selected = it.selected ?: p.bloodGroup) } },
                onFailure = { e -> if (e === DonError.SessionExpired) auth.logout() },
            )
        }
    }

    fun select(group: BloodGroup) = _state.update { it.copy(selected = group) }
}

@Composable
/** Compatibility guide, shown in the "Compatibility" tab of the Learn screen. */
fun GuideContent() {
    val container = LocalContext.current.appContainer()
    val vm: GuideViewModel = viewModel(factory = viewModelFactory {
        initializer { GuideViewModel(container.donorRepository, container.authRepository) }
    })
    val state by vm.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { vm.load() }

    run {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.g2_guide_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold)
                Text(stringResource(R.string.g2_guide_subtitle), color = Muted)
            }

            FormCard {
                BloodGroupSelector(state.selected, vm::select, error = null)
                if (state.selected != null && state.selected == state.mine) {
                    Text(stringResource(R.string.g2_guide_mine), color = Crimson, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall)
                }
            }

            state.selected?.let { group ->
                FormCard {
                    SectionTitle(stringResource(R.string.g2_guide_can_donate_to, group.label))
                    GroupChips(Compatibility.canDonateTo(group))
                }
                FormCard {
                    SectionTitle(stringResource(R.string.g2_guide_can_receive_from, group.label))
                    GroupChips(Compatibility.canReceiveFrom(group))
                }
            }

            FormCard {
                SectionTitle(stringResource(R.string.g2_guide_good_to_know))
                Text(stringResource(R.string.g2_guide_o_neg), style = MaterialTheme.typography.bodyMedium)
                Text(stringResource(R.string.g2_guide_ab_pos), style = MaterialTheme.typography.bodyMedium)
                Text(
                    stringResource(R.string.g2_guide_note),
                    style = MaterialTheme.typography.bodySmall, color = Muted,
                )
            }
        }
    }
}

/** Static chips laid out 4 per row (at most 8 groups). */
@Composable
private fun GroupChips(groups: List<BloodGroup>) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        groups.chunked(4).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { g ->
                    Surface(
                        color = Blush,
                        contentColor = DarkCrimson,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, Border),
                        modifier = Modifier.weight(1f).height(42.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) { Text(g.label, fontWeight = FontWeight.Bold) }
                    }
                }
                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}
