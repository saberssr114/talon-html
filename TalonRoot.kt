package com.talon.vault.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.talon.vault.domain.model.ThemeMode
import com.talon.vault.domain.model.VaultItem
import com.talon.vault.ui.screens.ChangePinScreen
import com.talon.vault.ui.screens.HomeScreen
import com.talon.vault.ui.screens.OnboardingScreen
import com.talon.vault.ui.screens.SettingsScreen
import com.talon.vault.ui.screens.SetupPinScreen
import com.talon.vault.ui.screens.SplashScreen
import com.talon.vault.ui.screens.UnlockScreen
import com.talon.vault.ui.screens.ViewerScreen
import com.talon.vault.ui.theme.TalonTheme

/**
 * Root composable: applies theme + language/RTL, renders the current route, and overlays
 * global dialogs (recovery code, import progress) and the snackbar host.
 */
@Composable
fun TalonRoot(
    vm: AppViewModel,
    onPickImport: () -> Unit,
    onRequestExport: (VaultItem) -> Unit
) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val route by vm.route.collectAsStateWithLifecycle()
    val recoveryNotice by vm.recoveryNotice.collectAsStateWithLifecycle()
    val importState by vm.importState.collectAsStateWithLifecycle()
    val toast by vm.toast.collectAsStateWithLifecycle()

    val darkTheme = when (settings.theme) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }
    val language = settings.language
    val direction = if (language.rtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    TalonTheme(darkTheme = darkTheme) {
        CompositionLocalProvider(
            LocalLanguage provides language,
            androidx.compose.ui.platform.LocalLayoutDirection provides direction
        ) {
            SystemBarsEffect(darkTheme = darkTheme)
            val snackbarHostState = remember { SnackbarHostState() }
            var snackbarIsError by remember { mutableStateOf(false) }
            LaunchedEffect(toast) {
                val message = toast ?: return@LaunchedEffect
                snackbarIsError = message.isError
                snackbarHostState.showSnackbar(message = message.text, duration = SnackbarDuration.Short)
                vm.clearToast()
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
            ) {
                when (route) {
                    Route.SPLASH -> SplashScreen(onFinished = { vm.boot() })
                    Route.ONBOARDING -> OnboardingScreen(onFinish = { vm.finishOnboarding() })
                    Route.SETUP -> SetupPinScreen(vm)
                    Route.UNLOCK -> UnlockScreen(vm)
                    Route.HOME -> HomeScreen(vm = vm, onPickImport = onPickImport)
                    Route.VIEWER -> ViewerScreen(vm = vm, onRequestExport = onRequestExport)
                    Route.SETTINGS -> SettingsScreen(vm)
                    Route.CHANGE_PIN -> ChangePinScreen(vm)
                }

                recoveryNotice?.let { notice ->
                    RecoveryCodeDialog(notice = notice, onAcknowledge = { vm.acknowledgeRecovery() })
                }

                importState?.let { state ->
                    ImportProgressDialog(state = state)
                }

                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) { data ->
                    val isError = snackbarIsError
                    Snackbar(
                        snackbarData = data,
                        shape = RoundedCornerShape(14.dp),
                        containerColor = if (isError) {
                            MaterialTheme.colorScheme.errorContainer
                        } else {
                            MaterialTheme.colorScheme.inverseSurface
                        },
                        contentColor = if (isError) {
                            MaterialTheme.colorScheme.onErrorContainer
                        } else {
                            MaterialTheme.colorScheme.inverseOnSurface
                        }
                    )
                }
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
private fun SystemBarsEffect(darkTheme: Boolean) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = view.context.findActivity()?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }
}
