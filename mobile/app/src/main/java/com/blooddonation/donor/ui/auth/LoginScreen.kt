package com.blooddonation.donor.ui.auth

import com.blooddonation.donor.util.AppStrings
import com.blooddonation.donor.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.blooddonation.donor.BuildConfig
import com.blooddonation.donor.appContainer
import com.blooddonation.donor.data.repository.AuthRepository
import com.blooddonation.donor.ui.components.*
import com.blooddonation.donor.ui.theme.*
import com.blooddonation.donor.ui.toUserMessage
import com.blooddonation.donor.util.Validators
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val emailError: String? = null,
    val passwordError: String? = null,
    val error: String? = null,
    val loading: Boolean = false,
)

class LoginViewModel(private val auth: AuthRepository) : ViewModel() {
    private val _state = MutableStateFlow(LoginUiState())
    val state: StateFlow<LoginUiState> = _state.asStateFlow()

    fun onEmail(v: String) = _state.update { it.copy(email = v, emailError = null, error = null) }
    fun onPassword(v: String) = _state.update { it.copy(password = v, passwordError = null, error = null) }

    fun submit() {
        val s = _state.value
        if (s.loading) return
        val emailError = Validators.email(s.email)
        val passwordError = if (s.password.isEmpty()) AppStrings.get(R.string.g4_login_enter_password) else null
        if (emailError != null || passwordError != null) {
            _state.update { it.copy(emailError = emailError, passwordError = passwordError) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            // On success the session is saved and the app root switches to the donor home.
            auth.login(s.email, s.password).onFailure { e ->
                _state.update { it.copy(error = e.toUserMessage()) }
            }
            _state.update { it.copy(loading = false) }
        }
    }
}

@Composable
fun LoginRoute(registered: Boolean, onCreateAccount: () -> Unit) {
    val container = LocalContext.current.appContainer()
    val vm: LoginViewModel = viewModel(factory = viewModelFactory {
        initializer { LoginViewModel(container.authRepository) }
    })
    val state by vm.state.collectAsStateWithLifecycle()
    LoginScreen(state, registered, vm::onEmail, vm::onPassword, vm::submit, onCreateAccount)
}

@Composable
fun LoginScreen(
    state: LoginUiState,
    registered: Boolean,
    onEmail: (String) -> Unit,
    onPassword: (String) -> Unit,
    onSubmit: () -> Unit,
    onCreateAccount: () -> Unit,
) {
    AuthScaffold(logoHeight = 170.dp) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(R.string.g4_login_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold)
            Text(
                stringResource(R.string.g4_login_subtitle),
                color = Muted, textAlign = TextAlign.Center,
            )
        }

        if (registered) Banner(stringResource(R.string.g4_login_registered), BannerKind.Success)
        state.error?.let { Banner(it) }

        FormCard {
            AppTextField(
                value = state.email, onValueChange = onEmail, label = stringResource(R.string.g4_email),
                leadingIcon = Icons.Default.Email,
                error = state.emailError, keyboardType = KeyboardType.Email,
            )
            AppTextField(
                value = state.password, onValueChange = onPassword, label = stringResource(R.string.g4_password),
                leadingIcon = Icons.Default.Lock,
                error = state.passwordError, isPassword = true,
                imeAction = ImeAction.Done, onDone = onSubmit,
            )
            PrimaryButton(stringResource(R.string.g4_login_button), onSubmit, loading = state.loading)
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.g4_login_new_donor), color = Muted)
            TextButton(onClick = onCreateAccount) {
                Text(stringResource(R.string.g4_login_create_account), color = Crimson, fontWeight = FontWeight.Bold)
            }
        }

        if (BuildConfig.USE_FAKE_BACKEND) {
            Surface(color = Blush, shape = MaterialTheme.shapes.medium) {
                Text(
                    stringResource(R.string.g4_login_demo),
                    style = MaterialTheme.typography.bodySmall, color = Muted,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }
    }
}
