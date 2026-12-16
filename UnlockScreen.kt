package com.talon.vault.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.talon.vault.core.i18n.fmt
import com.talon.vault.ui.AppViewModel
import com.talon.vault.ui.LocalLanguage
import com.talon.vault.ui.RecoveryResult
import com.talon.vault.ui.UnlockResult
import com.talon.vault.ui.components.IconCircle
import com.talon.vault.ui.components.PinEntry
import com.talon.vault.ui.tr
import kotlinx.coroutines.delay

private const val RECOVERY_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

private fun cleanRecoveryInput(raw: String): String =
    raw.uppercase().filter { it in RECOVERY_ALPHABET }.take(16)

private fun formatRecoveryCode(clean: String): String =
    clean.chunked(4).joinToString("-")

@Composable
fun UnlockScreen(vm: AppViewModel) {
    val scheme = MaterialTheme.colorScheme
    var recoveryMode by remember { mutableStateOf(false) }
    val lockoutUntil by vm.lockoutUntil.collectAsStateWithLifecycle()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(scheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding()
    ) {
        if (recoveryMode) {
            RecoveryFlow(vm, onBackToPin = { recoveryMode = false })
        } else {
            PinUnlock(vm, lockoutUntil = lockoutUntil, onForgot = { recoveryMode = true })
        }
    }
}

@Composable
private fun PinUnlock(vm: AppViewModel, lockoutUntil: Long, onForgot: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val language = LocalLanguage.current
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    // Counts down only while a lockout is active; idle when lockoutUntil == 0.
    val remaining by produceState(
        initialValue = (lockoutUntil - System.currentTimeMillis()).coerceAtLeast(0L),
        key1 = lockoutUntil
    ) {
        while (true) {
            val left = lockoutUntil - System.currentTimeMillis()
            value = left.coerceAtLeast(0L)
            if (left <= 0L) break
            delay(200L)
        }
    }
    val lockedOut = remaining > 0L
    val secondsLeft = ((remaining + 999L) / 1000L).toInt().coerceAtLeast(1)
    val displayedError = if (lockedOut) tr("err_locked_out", tr("time_sec", secondsLeft)) else error

    LaunchedEffect(pin) {
        if (pin.length != 6 || busy || lockedOut) return@LaunchedEffect
        busy = true
        when (val result = vm.unlock(pin)) {
            is UnlockResult.Success -> pin = ""
            is UnlockResult.WrongPin -> {
                error = language.fmt("err_wrong_pin", result.attemptsLeft)
                pin = ""
            }
            is UnlockResult.LockedOut -> {
                error = null
                pin = ""
            }
            is UnlockResult.Failure -> {
                error = result.message
                pin = ""
            }
        }
        busy = false
    }

    PinEntry(
        title = tr("unlock_title"),
        subtitle = tr("unlock_sub"),
        pin = pin,
        error = displayedError,
        enabled = !busy && !lockedOut,
        busy = busy,
        onDigit = { digit ->
            if (pin.length < 6 && !busy && !lockedOut) {
                if (error != null) error = null
                pin += digit
            }
        },
        onBackspace = { if (pin.isNotEmpty() && !busy) pin = pin.dropLast(1) },
        modifier = Modifier.fillMaxSize()
    ) {
        TextButton(onClick = onForgot, enabled = !busy) {
            Text(
                text = tr("unlock_recovery_link"),
                color = if (lockedOut) scheme.primary else scheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun RecoveryFlow(vm: AppViewModel, onBackToPin: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val language = LocalLanguage.current
    var step by remember { mutableIntStateOf(0) } // 0 = code, 1 = new PIN, 2 = confirm PIN
    var codeClean by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    fun backOne() {
        if (busy) return
        if (step > 0) {
            step = 0
            pin = ""
            newPin = ""
            error = null
        } else {
            onBackToPin()
        }
    }

    BackHandler { backOne() }

    LaunchedEffect(pin, step) {
        if (step == 0 || pin.length != 6 || busy) return@LaunchedEffect
        when (step) {
            1 -> {
                newPin = pin
                pin = ""
                error = null
                step = 2
            }
            else -> {
                if (pin != newPin) {
                    error = language.fmt("err_pin_mismatch")
                    pin = ""
                    newPin = ""
                    step = 1
                } else {
                    busy = true
                    error = null
                    when (val result = vm.unlockWithRecovery(codeClean, pin)) {
                        is RecoveryResult.Success -> {
                            pin = ""
                            newPin = ""
                            step = 0
                        }
                        is RecoveryResult.Failure -> {
                            error = result.message
                            pin = ""
                            newPin = ""
                            step = 0
                        }
                    }
                    busy = false
                }
            }
        }
    }

    if (step == 0) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(20.dp))
            IconCircle(
                icon = Icons.Rounded.Key,
                size = 68.dp,
                iconSize = 30.dp,
                container = scheme.primaryContainer.copy(alpha = 0.55f),
                tint = scheme.primary
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = tr("recovery_title"),
                style = MaterialTheme.typography.headlineSmall,
                color = scheme.onBackground,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = tr("recovery_sub"),
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(24.dp))
            OutlinedTextField(
                value = formatRecoveryCode(codeClean),
                onValueChange = { raw ->
                    codeClean = cleanRecoveryInput(raw)
                    if (error != null) error = null
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !busy,
                singleLine = true,
                label = { Text(tr("recovery_code_label")) },
                placeholder = { Text("XXXX-XXXX-XXXX-XXXX", letterSpacing = 1.sp) },
                isError = error != null,
                textStyle = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 1.5.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Characters,
                    keyboardType = KeyboardType.Ascii,
                    imeAction = ImeAction.Done
                ),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = scheme.primary,
                    unfocusedBorderColor = scheme.outline,
                    errorBorderColor = scheme.error,
                    focusedContainerColor = scheme.surfaceContainerLow,
                    unfocusedContainerColor = scheme.surfaceContainerLow,
                    disabledContainerColor = scheme.surfaceContainerLow
                )
            )
            if (error != null) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = error ?: "",
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.error,
                    textAlign = TextAlign.Center
                )
            }
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = {
                    if (codeClean.length == 16) {
                        error = null
                        pin = ""
                        newPin = ""
                        step = 1
                    } else {
                        error = language.fmt("recovery_invalid")
                    }
                },
                enabled = !busy,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = scheme.primary,
                    contentColor = scheme.onPrimary
                )
            ) {
                Text(tr("recovery_continue"), style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.weight(1f))
            TextButton(onClick = { if (!busy) onBackToPin() }, enabled = !busy) {
                Text(tr("recovery_back"), color = scheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(12.dp))
        }
    } else {
        val title = if (step == 1) tr("recovery_new_pin") else tr("setup_confirm_title")
        val subtitle = if (step == 1) tr("setup_sub") else tr("setup_confirm_sub")
        PinEntry(
            title = title,
            subtitle = subtitle,
            pin = pin,
            error = error,
            enabled = !busy,
            busy = busy,
            onDigit = { digit ->
                if (pin.length < 6 && !busy) {
                    if (error != null) error = null
                    pin += digit
                }
            },
            onBackspace = { if (pin.isNotEmpty() && !busy) pin = pin.dropLast(1) },
            modifier = Modifier.fillMaxSize()
        ) {
            TextButton(onClick = { backOne() }, enabled = !busy) {
                Text(tr("action_back"), color = scheme.onSurfaceVariant)
            }
        }
    }
}
