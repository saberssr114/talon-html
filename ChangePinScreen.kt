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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.talon.vault.ui.AppViewModel
import com.talon.vault.ui.ChangePinResult
import com.talon.vault.ui.components.PinEntry
import com.talon.vault.ui.tr

/** Change PIN: verify old PIN, choose a new one and confirm. The recovery code stays valid. */
@Composable
fun ChangePinScreen(vm: AppViewModel) {
    val scheme = MaterialTheme.colorScheme
    var stage by remember { mutableIntStateOf(0) } // 0 old, 1 new, 2 confirm
    var oldPin by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val mismatchText = tr("err_pin_mismatch")

    LaunchedEffect(pin, stage) {
        if (pin.length != 6 || busy) return@LaunchedEffect
        when (stage) {
            0 -> {
                oldPin = pin
                pin = ""
                stage = 1
                error = null
            }
            1 -> {
                newPin = pin
                pin = ""
                stage = 2
                error = null
            }
            else -> {
                if (pin != newPin) {
                    error = mismatchText
                    pin = ""
                    newPin = ""
                    stage = 1
                } else {
                    val candidate = pin
                    busy = true
                    error = null
                    when (val result = vm.changePin(oldPin, candidate)) {
                        is ChangePinResult.Success -> {
                            pin = ""
                            stage = 0
                            oldPin = ""
                            newPin = ""
                        }
                        is ChangePinResult.WrongOld -> {
                            error = result.message
                            pin = ""
                            oldPin = ""
                            newPin = ""
                            stage = 0
                        }
                        is ChangePinResult.Failure -> {
                            error = result.message
                            pin = ""
                        }
                    }
                    busy = false
                }
            }
        }
    }

    val title = when (stage) {
        0 -> tr("change_pin_old")
        1 -> tr("change_pin_new")
        else -> tr("change_pin_confirm")
    }
    val subtitle = when (stage) {
        0 -> tr("change_pin_title")
        1 -> tr("setup_sub")
        else -> tr("setup_confirm_sub")
    }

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
        modifier = Modifier
            .fillMaxSize()
            .background(scheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding()
    ) {
        if (!busy) {
            TextButton(onClick = {
                when (stage) {
                    0 -> vm.closeChangePin()
                    1 -> {
                        stage = 0; pin = ""; oldPin = ""; newPin = ""; error = null
                    }
                    else -> {
                        stage = 1; pin = ""; newPin = ""; error = null
                    }
                }
            }) {
                Text(text = tr("action_back"), color = scheme.onSurfaceVariant)
            }
        }
    }
}
