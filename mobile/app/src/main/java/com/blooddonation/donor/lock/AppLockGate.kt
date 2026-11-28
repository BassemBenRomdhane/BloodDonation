package com.blooddonation.donor.lock

import android.os.SystemClock
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.blooddonation.donor.R
import com.blooddonation.donor.appContainer
import com.blooddonation.donor.ui.components.PrimaryButton
import com.blooddonation.donor.ui.theme.AuthBackground
import com.blooddonation.donor.ui.theme.Crimson
import com.blooddonation.donor.ui.theme.DarkCrimson
import com.blooddonation.donor.ui.theme.Muted
import com.blooddonation.donor.util.findActivity

/** True once the donor has unlocked the app in this process. Reset when the app is left for a while. */
object AppLockState {
    var unlocked by mutableStateOf(false)
}

private const val RELOCK_AFTER_MS = 30_000L

/** Shows [content] only when the app lock is off, or after the donor unlocks with fingerprint / screen lock. */
@Composable
fun AppLockGate(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val store = context.appContainer().localStore
    val lockEnabled by store.lockEnabled.collectAsStateWithLifecycle<Boolean?>(initialValue = null)
    var backgroundedAt by remember { mutableStateOf(0L) }
    var error by remember { mutableStateOf<String?>(null) }
    val available = remember(lockEnabled) { BiometricHelper.isAvailable(context) }

    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { backgroundedAt = SystemClock.elapsedRealtime() }
    LifecycleEventEffect(Lifecycle.Event.ON_START) {
        if (backgroundedAt != 0L && SystemClock.elapsedRealtime() - backgroundedAt > RELOCK_AFTER_MS) {
            AppLockState.unlocked = false
        }
    }

    // If the phone no longer has a fingerprint or screen lock, switch the lock off instead of locking the donor out.
    LaunchedEffect(lockEnabled, available) {
        if (lockEnabled == true && !available) store.setLockEnabled(false)
    }

    val locked = lockEnabled == true && available && !AppLockState.unlocked
    val activity = context.findActivity()
    val promptTitle = stringResource(R.string.g1_lock_prompt_title)
    val promptSubtitle = stringResource(R.string.g1_lock_prompt_sub)

    fun unlock() {
        if (activity == null) return
        BiometricHelper.authenticate(
            activity, promptTitle, promptSubtitle,
            onSuccess = { error = null; AppLockState.unlocked = true },
            onFailure = { error = it },
        )
    }

    LaunchedEffect(locked) { if (locked) unlock() }

    when {
        lockEnabled == null -> Box(Modifier.fillMaxSize().background(AuthBackground), Alignment.Center) {
            CircularProgressIndicator(color = Crimson)
        }
        locked -> LockScreen(error = error, onUnlock = { unlock() })
        else -> content()
    }
}

@Composable
private fun LockScreen(error: String?, onUnlock: () -> Unit) {
    Box(Modifier.fillMaxSize().background(AuthBackground).systemBarsPadding().padding(24.dp)) {
        Column(
            Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Image(
                painter = painterResource(R.drawable.logo_full),
                contentDescription = stringResource(R.string.app_name),
                modifier = Modifier.height(150.dp),
                contentScale = ContentScale.Fit,
            )
            Text(stringResource(R.string.g1_lock_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold)
            Text(stringResource(R.string.g1_lock_text), color = Muted, textAlign = TextAlign.Center)
            if (error != null) Text(error, color = DarkCrimson, textAlign = TextAlign.Center)
            PrimaryButton(stringResource(R.string.g1_lock_unlock), onUnlock)
        }
    }
}
