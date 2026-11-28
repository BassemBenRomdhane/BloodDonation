package com.blooddonation.donor.ui.auth

import com.blooddonation.donor.util.AppStrings
import com.blooddonation.donor.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role as UiRole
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
import com.blooddonation.donor.appContainer
import com.blooddonation.donor.data.model.DonError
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

data class RegisterUiState(
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val password: String = "",
    val consent: Boolean = false,
    val fullNameError: String? = null,
    val emailError: String? = null,
    val phoneError: String? = null,
    val passwordError: String? = null,
    val consentError: String? = null,
    val error: String? = null,
    val loading: Boolean = false,
    val registered: Boolean = false,
)

class RegisterViewModel(private val auth: AuthRepository) : ViewModel() {
    private val _state = MutableStateFlow(RegisterUiState())
    val state: StateFlow<RegisterUiState> = _state.asStateFlow()

    fun onFullName(v: String) = _state.update { it.copy(fullName = v, fullNameError = null) }
    fun onEmail(v: String) = _state.update { it.copy(email = v, emailError = null) }
    fun onPhone(v: String) = _state.update { it.copy(phone = v, phoneError = null) }
    fun onPassword(v: String) = _state.update { it.copy(password = v, passwordError = null) }
    fun onConsent(v: Boolean) = _state.update { it.copy(consent = v, consentError = null) }

    fun submit() {
        val s = _state.value
        if (s.loading) return

        // 5b / 3a: report invalid fields and missing consent before calling the server
        val checked = s.copy(
            fullNameError = Validators.fullName(s.fullName),
            emailError = Validators.email(s.email),
            phoneError = Validators.phone(s.phone),
            passwordError = Validators.password(s.password),
            consentError = if (!s.consent) AppStrings.get(R.string.g4_reg_consent_error) else null,
            error = null,
        )
        if (listOf(checked.fullNameError, checked.emailError, checked.phoneError, checked.passwordError, checked.consentError).any { it != null }) {
            _state.value = checked
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            auth.register(s.fullName, s.email, s.phone, s.password, s.consent).fold(
                onSuccess = { _state.update { it.copy(loading = false, registered = true) } },
                onFailure = { e ->
                    _state.update {
                        when (e) {
                            DonError.EmailAlreadyUsed -> it.copy(loading = false, emailError = e.toUserMessage()) // 5a
                            else -> it.copy(loading = false, error = e.toUserMessage())
                        }
                    }
                },
            )
        }
    }
}

@Composable
fun RegisterRoute(onBack: () -> Unit, onRegistered: () -> Unit) {
    val container = LocalContext.current.appContainer()
    val vm: RegisterViewModel = viewModel(factory = viewModelFactory {
        initializer { RegisterViewModel(container.authRepository) }
    })
    val state by vm.state.collectAsStateWithLifecycle()

    LaunchedEffect(state.registered) { if (state.registered) onRegistered() }

    AuthScaffold(logoHeight = 120.dp) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(R.string.g4_reg_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold)
            Text(
                stringResource(R.string.g4_reg_subtitle),
                color = Muted, textAlign = TextAlign.Center,
            )
        }

        state.error?.let { Banner(it) }

        FormCard {
            AppTextField(state.fullName, vm::onFullName, stringResource(R.string.g4_full_name), leadingIcon = Icons.Default.Person, error = state.fullNameError)
            AppTextField(state.email, vm::onEmail, stringResource(R.string.g4_email), leadingIcon = Icons.Default.Email, error = state.emailError, keyboardType = KeyboardType.Email)
            AppTextField(state.phone, vm::onPhone, stringResource(R.string.g4_phone), leadingIcon = Icons.Default.Phone, error = state.phoneError, keyboardType = KeyboardType.Phone)
            AppTextField(
                state.password, vm::onPassword, stringResource(R.string.g4_password), leadingIcon = Icons.Default.Lock, error = state.passwordError,
                isPassword = true, imeAction = ImeAction.Done, onDone = vm::submit,
            )

            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .toggleable(value = state.consent, role = UiRole.Checkbox, onValueChange = vm::onConsent),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(
                    checked = state.consent, onCheckedChange = null,
                    colors = CheckboxDefaults.colors(checkedColor = Crimson),
                )
                Spacer(Modifier.width(10.dp))
                Text(stringResource(R.string.g4_reg_consent), style = MaterialTheme.typography.bodyMedium)
            }
            state.consentError?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            PrimaryButton(stringResource(R.string.g4_reg_button), vm::submit, loading = state.loading)
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.g4_reg_already), color = Muted)
            TextButton(onClick = onBack) { Text(stringResource(R.string.g4_login_button), color = Crimson, fontWeight = FontWeight.Bold) }
        }
    }
}
