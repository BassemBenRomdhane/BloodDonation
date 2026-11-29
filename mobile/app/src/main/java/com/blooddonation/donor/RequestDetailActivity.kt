package com.blooddonation.donor

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.blooddonation.donor.data.local.SessionState
import com.blooddonation.donor.data.model.BloodRequest
import com.blooddonation.donor.ui.requests.RequestDetailRoute
import com.blooddonation.donor.ui.requests.RequestsViewModel

/**
 * Second activity of the app: the detail of one blood request.
 *
 * It is started with an EXPLICIT intent from the request list ([intent]) that carries two extras:
 *  - [EXTRA_REQUEST_ID]    (Long)   which request to show, used to find it in the list loaded from the server;
 *  - [EXTRA_HOSPITAL_NAME] (String) shown at once while the data is loading.
 * From this screen the donor also uses IMPLICIT intents: call (ACTION_DIAL), directions (ACTION_VIEW geo:)
 * and share (ACTION_SEND).
 */
class RequestDetailActivity : DonorActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Read the parameters sent by the calling activity.
        val requestId = intent.getLongExtra(EXTRA_REQUEST_ID, -1L)
        val hospitalName = intent.getStringExtra(EXTRA_HOSPITAL_NAME)
        if (requestId < 0) { finish(); return }
        setDonorContent { DetailContent(requestId, hospitalName) }
    }

    @Composable
    private fun DetailContent(requestId: Long, hospitalName: String?) {
        val container = appContainer()
        val session by container.sessionStore.state.collectAsStateWithLifecycle(initialValue = SessionState.Loading)
        when (val s = session) {
            SessionState.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
            // Logged out (for example the session expired): nothing to show here.
            SessionState.LoggedOut -> LaunchedEffect(Unit) { finish() }
            is SessionState.LoggedIn -> {
                val vm: RequestsViewModel = viewModel(
                    key = "requests-${s.session.email}",
                    factory = viewModelFactory {
                        initializer {
                            RequestsViewModel(s.session.email, container.requestsRepository, container.authRepository, container.localStore)
                        }
                    },
                )
                LaunchedEffect(vm) { vm.refresh() }
                RequestDetailRoute(requestId = requestId, vm = vm, hospitalName = hospitalName, onBack = { finish() })
            }
        }
    }

    companion object {
        const val EXTRA_REQUEST_ID = "com.blooddonation.donor.extra.REQUEST_ID"
        const val EXTRA_HOSPITAL_NAME = "com.blooddonation.donor.extra.HOSPITAL_NAME"

        /** Explicit intent (the target class is named) with the parameters of the request to open. */
        fun intent(context: Context, request: BloodRequest): Intent =
            Intent(context, RequestDetailActivity::class.java)
                .putExtra(EXTRA_REQUEST_ID, request.id)
                .putExtra(EXTRA_HOSPITAL_NAME, request.hospitalName)
    }
}
