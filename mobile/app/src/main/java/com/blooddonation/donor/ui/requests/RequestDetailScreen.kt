package com.blooddonation.donor.ui.requests

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.blooddonation.donor.R
import com.blooddonation.donor.data.model.Urgency
import com.blooddonation.donor.ui.components.*
import com.blooddonation.donor.ui.theme.*
import com.blooddonation.donor.util.RequestRules
import kotlinx.coroutines.launch

/**
 * Detail of one blood request, shown by RequestDetailActivity. The request is found from the [requestId]
 * received in the intent extras, so only a number travels between the two screens.
 * [hospitalName] (also an extra) is displayed while the list is still loading.
 */
@Composable
fun RequestDetailRoute(requestId: Long, vm: RequestsViewModel, onBack: () -> Unit, hospitalName: String? = null) {
    val context = LocalContext.current
    val state by vm.state.collectAsStateWithLifecycle()
    val request = state.items.firstOrNull { it.id == requestId }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val noPhoneApp = stringResource(R.string.request_no_phone_app)
    val noMapsApp = stringResource(R.string.request_no_maps_app)
    val noShareApp = stringResource(R.string.g5_no_share_app)
    val shareTitle = stringResource(R.string.g5_share)
    val shareText = request?.let {
        stringResource(R.string.g5_share_text, it.hospitalName, it.bloodGroup.label, it.unitsNeeded, RequestRules.dueLabel(it.neededBy))
    }

    fun startOrWarn(intent: Intent, failure: String) {
        runCatching { context.startActivity(intent) }.onFailure { scope.launch { snackbar.showSnackbar(failure) } }
    }

    Scaffold(
        topBar = { BackTopBar(stringResource(R.string.request_details_title), onBack) },
        snackbarHost = { SnackbarHost(snackbar) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        if (request == null && !state.loaded && state.error == null) {
            // First load still running (the activity was just opened).
            Column(
                Modifier.padding(padding).fillMaxSize().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                hospitalName?.let { Text(it, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold) }
                CircularProgressIndicator()
            }
            return@Scaffold
        }
        if (request == null) {
            // The request was closed by the hospital while the donor was reading the list.
            Column(Modifier.padding(padding).fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Banner(stringResource(R.string.request_not_found))
                PrimaryButton(stringResource(R.string.g3_back_to_requests), onBack)
            }
            return@Scaffold
        }
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            FormCard {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    when (request.urgency) {
                        Urgency.CRITICAL -> Tag(stringResource(R.string.g3_tag_critical), Crimson, Color.White)
                        Urgency.URGENT -> Tag(stringResource(R.string.g3_tag_urgent), ErrorBg, DarkCrimson)
                        Urgency.NORMAL -> Tag(stringResource(R.string.g3_tag_normal), Border, Muted)
                    }
                }
                Text(request.hospitalName, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
                if (request.hospitalAddress.isNotBlank()) Text(request.hospitalAddress, color = Muted)
            }
            FormCard {
                SectionTitle(stringResource(R.string.g3_blood_needed))
                InfoRow(stringResource(R.string.request_blood_group), request.bloodGroup.label)
                InfoRow(stringResource(R.string.request_units), request.unitsNeeded.toString())
                InfoRow(stringResource(R.string.request_needed_by), RequestRules.dueLabel(request.neededBy))
                RequestRules.distanceLabel(request.distanceKm)?.let { InfoRow(stringResource(R.string.request_distance), it) }
                if (request.compatible) {
                    Banner(stringResource(R.string.g3_compatible), BannerKind.Success)
                } else {
                    Text(stringResource(R.string.g3_incompatible), color = Muted)
                }
            }
            request.notes?.let { notes ->
                FormCard {
                    SectionTitle(stringResource(R.string.g3_notes_hospital))
                    Text(notes)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                request.hospitalPhone?.let { phone ->
                    SecondaryButton(stringResource(R.string.action_call), {
                        val number = phone.filter { it.isDigit() || it == '+' }
                        startOrWarn(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number")), noPhoneApp)
                    }, Modifier.weight(1f))
                }
                SecondaryButton(stringResource(R.string.g3_directions), {
                    val label = Uri.encode(request.hospitalName)
                    val geo = "geo:0,0?q=${request.hospitalLatitude},${request.hospitalLongitude}($label)"
                    startOrWarn(Intent(Intent.ACTION_VIEW, Uri.parse(geo)), noMapsApp)
                }, Modifier.weight(1f))
            }
            // Implicit intent with data: any messaging / mail app can receive the text.
            SecondaryButton(shareTitle, {
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, shareText.orEmpty())
                }
                startOrWarn(Intent.createChooser(send, shareTitle), noShareApp)
            }, Modifier.fillMaxWidth())
        }
    }
}
