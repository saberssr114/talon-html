package com.talon.vault.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.talon.vault.ui.AppViewModel
import com.talon.vault.ui.components.PinEntry
import com.talon.vault.ui.tr
import kotlinx.coroutines.launch

/** First-run vault creation: enter a 6-digit PIN, confirm it, then the one-time recovery code is shown. */
@Composable
fun SetupPinScreen(vm: AppViewModel) {
    val scheme = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    var stage by remember { mutableIntStateOf(0) } // 0 = choose, 1 = confirm
    var firstPin by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val mismatchText = tr("err_pin_mismatch")

    LaunchedEffect(pin, stage) {
        if (pin.length != 6 || busy) return@LaunchedEffect
        if (stage == 0) {
            firstPin = pin
            pin = ""
            stage = 1
            error = null
        } else if (pin != firstPin) {
            error = mismatchText
            pin = ""
            firstPin = ""
            stage = 0
        } else {
            val candidate = pin
            busy = true
            error = null
            val failure = vm.createVault(candidate)
            if (failure != null) {
                error = failure
                pin = ""
                firstPin = ""
                stage = 0
            } else {
                pin = ""
            }
            busy = false
        }
    }

    val title = if (stage == 0) tr("setup_title") else tr("setup_confirm_title")
    val subtitle = if (stage == 0) tr("setup_sub") else tr("setup_confirm_sub")

    PinEntry(
        title = title,
        subtitle = subtitle,
        pin = pin,
        error = error,
        enabled = !busy,
        busy = busy,
        onDigit = { digit ->
            if (pin.length < 6) {
                if (error != null && !busy) error = null
                pin += digit
            }
        },
        onBackspace = { if (pin.isNotEmpty() && !busy) pin = pin.dropLast(1) },
        modifier = Modifier
            .fillMaxSize()
            .background(scheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding()
    ) {
        if (stage == 1 && !busy) {
            TextButton(onClick = {
                scope.launch {
                    stage = 0
                    pin = ""
                    firstPin = ""
                    error = null
                }
            }) {
                Text(text = tr("action_back"), color = scheme.onSurfaceVariant)
            }
        }
    }
}
