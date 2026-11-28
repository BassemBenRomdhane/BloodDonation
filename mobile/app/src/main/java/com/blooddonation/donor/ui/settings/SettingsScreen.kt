package com.blooddonation.donor.ui.settings

import com.blooddonation.donor.util.AppStrings
import androidx.compose.ui.res.stringResource
import com.blooddonation.donor.R
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role as UiRole
import com.blooddonation.donor.BuildConfig
import com.blooddonation.donor.lock.AppLockState
import com.blooddonation.donor.lock.BiometricHelper
import com.blooddonation.donor.util.findActivity
import com.blooddonation.donor.appContainer
import com.blooddonation.donor.data.model.Account
import com.blooddonation.donor.data.model.DonError
import com.blooddonation.donor.data.repository.AccountRepository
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

data class PasswordDialogState(
    val current: String = "",
    val new: String = "",
    val currentError: String? = null,
    val newError: String? = null,
    val error: String? = null,
    val loading: Boolean = false,
)

data class SettingsUiState(
    val loading: Boolean = true,
    val loadError: String? = null,
    val account: Account? = null,
    val fullName: String = "",
    val phone: String = "",
    val fullNameError: String? = null,
    val phoneError: String? = null,
    val saving: Boolean = false,
    val message: String? = null,
    val password: PasswordDialogState? = null,
    val deleteDialog: Boolean = false,
    val deleting: Boolean = false,
) {
    val dirty: Boolean
        get() = account != null && (fullName.trim() != account.fullName || phone.trim() != account.phone)
}

class SettingsViewModel(
    private val accounts: AccountRepository,
    private val auth: AuthRepository,
    private val clearLocalData: (String) -> Unit,
) : ViewModel() {
    private val _state = MutableStateFlow(SettingsUiState())
    val state: StateFlow<SettingsUiState> = _state.asStateFlow()

    init { load() }

    /** Session expired -> log out; otherwise hand the message to the caller. */
    private suspend fun fail(e: Throwable, show: (String) -> Unit) {
        if (e === DonError.SessionExpired) auth.logout() else show(e.toUserMessage())
    }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, loadError = null) }
            accounts.getAccount().fold(
                onSuccess = { a ->
                    _state.update { it.copy(loading = false, account = a, fullName = a.fullName, phone = a.phone) }
                },
                onFailure = { e -> fail(e) { msg -> _state.update { it.copy(loading = false, loadError = msg) } } },
            )
        }
    }

    // ---- account details ----

    fun onName(v: String) = _state.update { it.copy(fullName = v, fullNameError = null) }
    fun onPhone(v: String) = _state.update { it.copy(phone = v, phoneError = null) }

    fun saveAccount() {
        val s = _state.value
        if (s.saving || !s.dirty) return
        val nameError = Validators.fullName(s.fullName)
        val phoneError = Validators.phone(s.phone)
        if (nameError != null || phoneError != null) {
            _state.update { it.copy(fullNameError = nameError, phoneError = phoneError) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(saving = true) }
            accounts.updateAccount(s.fullName, s.phone).fold(
                onSuccess = { a ->
                    _state.update {
                        it.copy(saving = false, account = a, fullName = a.fullName, phone = a.phone, message = AppStrings.get(R.string.g2_settings_account_updated))
                    }
                },
                onFailure = { e ->
                    _state.update { it.copy(saving = false) }
                    fail(e) { msg -> _state.update { it.copy(message = msg) } }
                },
            )
        }
    }

    // ---- change password ----

    private fun updatePassword(block: (PasswordDialogState) -> PasswordDialogState) =
        _state.update { s -> s.password?.let { s.copy(password = block(it)) } ?: s }

    fun openPassword() = _state.update { it.copy(password = PasswordDialogState()) }
    fun closePassword() = _state.update { it.copy(password = null) }
    fun onCurrentPassword(v: String) = updatePassword { it.copy(current = v, currentError = null, error = null) }
    fun onNewPassword(v: String) = updatePassword { it.copy(new = v, newError = null, error = null) }

    fun submitPassword() {
        val d = _state.value.password ?: return
        if (d.loading) return
        val currentError = if (d.current.isEmpty()) AppStrings.get(R.string.g2_settings_enter_current_pw) else null
        val newError = Validators.password(d.new) ?: (if (d.new == d.current) AppStrings.get(R.string.g2_settings_choose_different_pw) else null)
        if (currentError != null || newError != null) {
            updatePassword { it.copy(currentError = currentError, newError = newError) }
            return
        }
        viewModelScope.launch {
            updatePassword { it.copy(loading = true, error = null) }
            accounts.changePassword(d.current, d.new).fold(
                onSuccess = { _state.update { it.copy(password = null, message = AppStrings.get(R.string.g2_settings_password_changed)) } },
                onFailure = { e ->
                    when {
                        e === DonError.WrongPassword ->
                            updatePassword { it.copy(loading = false, currentError = e.toUserMessage()) }
                        e === DonError.SessionExpired -> auth.logout()
                        else -> updatePassword { it.copy(loading = false, error = e.toUserMessage()) }
                    }
                },
            )
        }
    }

    // ---- delete / log out ----

    fun openDelete() = _state.update { it.copy(deleteDialog = true) }
    fun closeDelete() = _state.update { it.copy(deleteDialog = false) }

    fun confirmDelete() {
        if (_state.value.deleting) return
        val email = _state.value.account?.email
        viewModelScope.launch {
            _state.update { it.copy(deleting = true) }
            // On success the session is cleared and the app returns to the login screen.
            accounts.deleteAccount().onSuccess {
                email?.let { clearLocalData(it) } // donation log, reminder and card copy are removed too
            }.onFailure { e ->
                _state.update { it.copy(deleting = false, deleteDialog = false) }
                fail(e) { msg -> _state.update { it.copy(message = msg) } }
            }
        }
    }

    fun logout() { viewModelScope.launch { auth.logout() } }
    fun messageShown() = _state.update { it.copy(message = null) }
}

@Composable
fun SettingsRoute(allowDelete: Boolean = true) {
    val container = LocalContext.current.appContainer()
    val vm: SettingsViewModel = viewModel(factory = viewModelFactory {
        initializer { SettingsViewModel(container.accountRepository, container.authRepository, container::clearLocalData) }
    })
    val state by vm.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lockEnabled by container.localStore.lockEnabled.collectAsStateWithLifecycle(initialValue = false)
    val lockSetupFirst = stringResource(R.string.g2_settings_lock_setup_first)
    val lockOnTitle = stringResource(R.string.g2_settings_lock_on_title)
    val lockOffTitle = stringResource(R.string.g2_settings_lock_off_title)

    // Turning the lock on or off asks for the fingerprint / screen lock first.
    val onLockToggle: (Boolean) -> Unit = { want ->
        val activity = context.findActivity()
        if (activity != null) {
            if (!BiometricHelper.isAvailable(context)) {
                scope.launch { snackbar.showSnackbar(lockSetupFirst) }
            } else {
                BiometricHelper.authenticate(
                    activity,
                    if (want) lockOnTitle else lockOffTitle,
                    null,
                    onSuccess = {
                        scope.launch {
                            container.localStore.setLockEnabled(want)
                            AppLockState.unlocked = true
                        }
                    },
                    onFailure = { msg -> scope.launch { snackbar.showSnackbar(msg) } },
                )
            }
        }
    }

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            vm.messageShown()
        }
    }

    Scaffold(
        topBar = { BrandTopBar() },
        snackbarHost = { SnackbarHost(snackbar) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        val account = state.account
        when {
            state.loading -> Box(Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Crimson)
            }
            account == null -> Column(
                Modifier.padding(padding).fillMaxSize().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
            ) {
                Banner(state.loadError ?: stringResource(R.string.g2_settings_load_failed))
                PrimaryButton(stringResource(R.string.g2_retry), vm::load)
            }
            else -> Column(
                Modifier
                    .padding(padding)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(stringResource(R.string.nav_settings), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold)

                FormCard {
                    SectionTitle(stringResource(R.string.g2_settings_account))
                    AppTextField(
                        state.fullName, vm::onName, stringResource(R.string.g2_settings_full_name),
                        leadingIcon = Icons.Default.Person, error = state.fullNameError,
                    )
                    InfoRow(stringResource(R.string.g2_settings_email), account.email)
                    AppTextField(
                        state.phone, vm::onPhone, stringResource(R.string.g2_settings_phone),
                        leadingIcon = Icons.Default.Phone, error = state.phoneError,
                        keyboardType = KeyboardType.Phone, imeAction = ImeAction.Done, onDone = vm::saveAccount,
                    )
                    PrimaryButton(stringResource(R.string.g2_save_changes), vm::saveAccount, loading = state.saving, enabled = state.dirty)
                }

                FormCard {
                    SectionTitle(stringResource(R.string.g2_settings_security))
                    InfoRow(stringResource(R.string.g2_settings_password), "••••••••")
                    SecondaryButton(stringResource(R.string.g2_settings_change_password), vm::openPassword)
                }

                FormCard {
                    SectionTitle(stringResource(R.string.g2_settings_privacy))
                    InfoRow(
                        stringResource(R.string.g2_settings_consent_label),
                        when {
                            !account.consentGiven -> stringResource(R.string.g2_settings_consent_not_given)
                            account.consentDate != null ->
                                stringResource(R.string.g2_settings_consent_given_on, account.consentDate.toString())
                            else -> stringResource(R.string.g2_settings_consent_given)
                        },
                    )
                    Text(
                        stringResource(R.string.g2_settings_privacy_note),
                        style = MaterialTheme.typography.bodySmall, color = Muted,
                    )
                }

                FormCard {
                    SectionTitle(stringResource(R.string.g2_settings_app_lock))
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .toggleable(value = lockEnabled, role = UiRole.Switch, onValueChange = onLockToggle),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(stringResource(R.string.g2_settings_lock_label), fontWeight = FontWeight.SemiBold)
                            Text(
                                stringResource(R.string.g2_settings_lock_hint),
                                style = MaterialTheme.typography.bodySmall, color = Muted,
                            )
                        }
                        Switch(
                            checked = lockEnabled, onCheckedChange = null,
                            colors = SwitchDefaults.colors(checkedTrackColor = Crimson, checkedThumbColor = Color.White),
                        )
                    }
                }

                SecondaryButton(stringResource(R.string.menu_logout), vm::logout)
                if (allowDelete) {
                    TextButton(onClick = vm::openDelete, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                        Text(stringResource(R.string.g2_settings_delete_account), color = DarkCrimson, fontWeight = FontWeight.SemiBold)
                    }
                }
                Text(
                    stringResource(R.string.g2_settings_version, BuildConfig.VERSION_NAME),
                    style = MaterialTheme.typography.bodySmall, color = Muted,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
            }
        }
    }

    state.password?.let { d ->
        ChangePasswordDialog(
            state = d,
            onCurrent = vm::onCurrentPassword,
            onNew = vm::onNewPassword,
            onSubmit = vm::submitPassword,
            onDismiss = vm::closePassword,
        )
    }

    if (state.deleteDialog) {
        AlertDialog(
            onDismissRequest = { if (!state.deleting) vm.closeDelete() },
            containerColor = Color.White,
            title = { Text(stringResource(R.string.g2_settings_delete_title)) },
            text = { Text(stringResource(R.string.g2_settings_delete_text)) },
            confirmButton = {
                TextButton(onClick = vm::confirmDelete, enabled = !state.deleting) {
                    Text(stringResource(if (state.deleting) R.string.g2_settings_deleting else R.string.g2_delete), color = DarkCrimson, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = vm::closeDelete, enabled = !state.deleting) { Text(stringResource(R.string.g2_cancel), color = Muted) }
            },
        )
    }
}

@Composable
private fun ChangePasswordDialog(
    state: PasswordDialogState,
    onCurrent: (String) -> Unit,
    onNew: (String) -> Unit,
    onSubmit: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = { if (!state.loading) onDismiss() },
        containerColor = Color.White,
        title = { Text(stringResource(R.string.g2_settings_change_password)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                state.error?.let { Banner(it) }
                AppTextField(
                    state.current, onCurrent, stringResource(R.string.g2_settings_current_password),
                    leadingIcon = Icons.Default.Lock, error = state.currentError, isPassword = true,
                )
                AppTextField(
                    state.new, onNew, stringResource(R.string.g2_settings_new_password),
                    leadingIcon = Icons.Default.Lock, error = state.newError, isPassword = true,
                    imeAction = ImeAction.Done, onDone = onSubmit,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onSubmit, enabled = !state.loading) {
                Text(stringResource(if (state.loading) R.string.g2_saving else R.string.g2_change), color = Crimson, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !state.loading) { Text(stringResource(R.string.g2_cancel), color = Muted) } },
    )
}
