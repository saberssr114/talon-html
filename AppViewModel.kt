package com.talon.vault.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.talon.vault.core.i18n.fmt
import com.talon.vault.core.util.formatBytes
import com.talon.vault.data.prefs.SettingsStore
import com.talon.vault.domain.model.Language
import com.talon.vault.domain.model.RecoveryInfo
import com.talon.vault.domain.model.ThemeMode
import com.talon.vault.domain.model.ToastMessage
import com.talon.vault.domain.model.VaultErrorCode
import com.talon.vault.domain.model.VaultException
import com.talon.vault.domain.model.VaultItem
import com.talon.vault.domain.model.VaultStats
import com.talon.vault.domain.repository.VaultRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

enum class Route { SPLASH, ONBOARDING, SETUP, UNLOCK, HOME, VIEWER, SETTINGS, CHANGE_PIN }

data class AppSettings(
    val language: Language = Language.EN,
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val onboardingSeen: Boolean = false
)

data class ImportUiState(
    val totalFiles: Int,
    val doneFiles: Int = 0,
    val currentName: String = "",
    val fraction: Float = 0f,
    val bytesDone: Long = 0L,
    val bytesTotal: Long = 0L
)

data class RecoveryNotice(val code: String, val fromRecovery: Boolean)

sealed interface ViewerState {
    data object Empty : ViewerState
    data class Loading(val item: VaultItem) : ViewerState
    data class Ready(val item: VaultItem, val file: File) : ViewerState
    data class Error(val item: VaultItem?, val message: String) : ViewerState
}

data class ShareRequest(val file: File, val mime: String, val name: String)

sealed interface UnlockResult {
    data object Success : UnlockResult
    data class WrongPin(val attemptsLeft: Int) : UnlockResult
    data class LockedOut(val until: Long) : UnlockResult
    data class Failure(val message: String) : UnlockResult
}

sealed interface RecoveryResult {
    data object Success : RecoveryResult
    data class Failure(val message: String) : RecoveryResult
}

sealed interface ChangePinResult {
    data object Success : ChangePinResult
    data class WrongOld(val message: String) : ChangePinResult
    data class Failure(val message: String) : ChangePinResult
}

/**
 * Single UI state holder. Screens are chosen from [route]; all vault work is delegated to
 * [VaultRepository] on background dispatchers and results are published as StateFlows.
 */
class AppViewModel(
    app: Application,
    private val settingsStore: SettingsStore,
    private val repo: VaultRepository
) : AndroidViewModel(app) {

    /* ── state ─────────────────────────────────────────── */

    private val _settings = MutableStateFlow(
        AppSettings(settingsStore.language, settingsStore.themeMode, settingsStore.onboardingSeen)
    )
    val settings: StateFlow<AppSettings> = _settings

    private val _route = MutableStateFlow(Route.SPLASH)
    val route: StateFlow<Route> = _route

    private val _items = MutableStateFlow<List<VaultItem>>(emptyList())
    val items: StateFlow<List<VaultItem>> = _items

    private val _stats = MutableStateFlow(VaultStats())
    val stats: StateFlow<VaultStats> = _stats

    private val _homeLoading = MutableStateFlow(false)
    val homeLoading: StateFlow<Boolean> = _homeLoading

    private val _homeError = MutableStateFlow<String?>(null)
    val homeError: StateFlow<String?> = _homeError

    private val _lockoutUntil = MutableStateFlow(repo.lockoutUntil())
    val lockoutUntil: StateFlow<Long> = _lockoutUntil

    private val _recoveryNotice = MutableStateFlow<RecoveryNotice?>(null)
    val recoveryNotice: StateFlow<RecoveryNotice?> = _recoveryNotice

    private val _viewerState = MutableStateFlow<ViewerState>(ViewerState.Empty)
    val viewerState: StateFlow<ViewerState> = _viewerState

    private val _importState = MutableStateFlow<ImportUiState?>(null)
    val importState: StateFlow<ImportUiState?> = _importState

    private val _toast = MutableStateFlow<ToastMessage?>(null)
    val toast: StateFlow<ToastMessage?> = _toast

    private val _shareRequests = MutableSharedFlow<ShareRequest>(extraBufferCapacity = 4)
    val shareRequests: SharedFlow<ShareRequest> = _shareRequests

    /** Incremented whenever the session is locked so late async results are discarded. */
    private var sessionEpoch = 0

    /* ── helpers ───────────────────────────────────────── */

    private val lang: Language get() = _settings.value.language
    private fun s(key: String): String = lang.let { com.talon.vault.core.i18n.I18n.t(it, key) }
    private fun f(key: String, vararg args: Any): String = lang.fmt(key, *args)

    private fun showToast(text: String, isError: Boolean = false) {
        _toast.value = ToastMessage(text, isError)
    }

    fun clearToast() {
        _toast.value = null
    }

    private fun localizeError(t: Throwable): String {
        val code = (t as? VaultException)?.code
        return when (code) {
            VaultErrorCode.WRONG_PIN, VaultErrorCode.LOCKED_OUT -> {
                val until = repo.lockoutUntil()
                val now = System.currentTimeMillis()
                if (until > now) {
                    f("err_locked_out", f("time_sec", ((until - now + 999) / 1000).toInt().coerceAtLeast(1)))
                } else {
                    val left = (MAX_ATTEMPTS - settingsStore.failedAttempts).coerceAtLeast(1)
                    f("err_wrong_pin", left)
                }
            }
            VaultErrorCode.WRONG_RECOVERY -> s("err_wrong_recovery")
            VaultErrorCode.PIN_INVALID -> s("err_pin_invalid")
            VaultErrorCode.PIN_MISMATCH -> s("err_pin_mismatch")
            VaultErrorCode.LOCKED -> s("err_locked")
            VaultErrorCode.NOT_FOUND -> s("err_not_found")
            VaultErrorCode.DECRYPT_FAILED -> s("err_decrypt")
            VaultErrorCode.IO -> f("err_io", t.message ?: s("err_unknown"))
            VaultErrorCode.EXPORT_FAILED -> f("err_export", t.message ?: s("err_unknown"))
            else -> s("err_unknown")
        }
    }

    /* ── boot / onboarding ─────────────────────────────── */

    fun boot() {
        if (_route.value != Route.SPLASH) return
        _route.value = when {
            !_settings.value.onboardingSeen -> Route.ONBOARDING
            !repo.isConfigured() -> Route.SETUP
            else -> Route.UNLOCK
        }
    }

    fun finishOnboarding() {
        settingsStore.onboardingSeen = true
        _settings.value = _settings.value.copy(onboardingSeen = true)
        _route.value = if (repo.isConfigured()) Route.UNLOCK else Route.SETUP
    }

    fun setLanguage(language: Language) {
        settingsStore.language = language
        _settings.value = _settings.value.copy(language = language)
    }

    fun setTheme(mode: ThemeMode) {
        settingsStore.themeMode = mode
        _settings.value = _settings.value.copy(theme = mode)
    }

    /* ── setup ─────────────────────────────────────────── */

    /** Creates the vault. Returns null on success, otherwise a localized error message. */
    suspend fun createVault(pin: String): String? {
        val epoch = sessionEpoch
        return try {
            val info: RecoveryInfo = withContext(Dispatchers.Default) { repo.setup(pin) }
            _recoveryNotice.value = RecoveryNotice(info.code, fromRecovery = false)
            if (epoch != sessionEpoch) {
                withContext(Dispatchers.IO) { repo.lock() }
                _route.value = Route.UNLOCK
            }
            null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            localizeError(e)
        }
    }

    /** User confirms they saved the recovery code (shown once, after setup or recovery). */
    fun acknowledgeRecovery() {
        val notice = _recoveryNotice.value ?: return
        _recoveryNotice.value = null
        if (_route.value == Route.SETUP) {
            if (repo.isUnlocked()) {
                viewModelScope.launch { loadHomeAndGo() }
            } else {
                _route.value = Route.UNLOCK
            }
        } else if (notice.fromRecovery) {
            // Already on Home; nothing else to do.
        }
    }

    private suspend fun loadHomeAndGo() {
        val epoch = sessionEpoch
        _homeLoading.value = true
        _homeError.value = null
        try {
            val list = withContext(Dispatchers.IO) { repo.listItems() }
            val st = withContext(Dispatchers.IO) { repo.stats() }
            if (epoch != sessionEpoch) return
            _items.value = list
            _stats.value = st
            _route.value = Route.HOME
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (epoch == sessionEpoch) {
                _homeError.value = localizeError(e)
                _route.value = Route.HOME
            }
        } finally {
            _homeLoading.value = false
        }
    }

    /* ── unlock ────────────────────────────────────────── */

    suspend fun unlock(pin: String): UnlockResult {
        val epoch = sessionEpoch
        return try {
            val list = withContext(Dispatchers.Default) { repo.unlock(pin) }
            if (epoch != sessionEpoch) {
                withContext(Dispatchers.IO) { repo.lock() }
                clearSession()
                _route.value = Route.UNLOCK
                return UnlockResult.Failure(s("err_locked"))
            }
            val st = withContext(Dispatchers.IO) { repo.stats() }
            _items.value = list.sortedByDescending { it.addedAt }
            _stats.value = st
            _homeError.value = null
            _homeLoading.value = false
            _viewerState.value = ViewerState.Empty
            _lockoutUntil.value = 0L
            _route.value = Route.HOME
            UnlockResult.Success
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val code = (e as? VaultException)?.code
            when (code) {
                VaultErrorCode.WRONG_PIN -> {
                    val until = repo.lockoutUntil()
                    if (until > System.currentTimeMillis()) {
                        _lockoutUntil.value = until
                        UnlockResult.LockedOut(until)
                    } else {
                        UnlockResult.WrongPin((MAX_ATTEMPTS - settingsStore.failedAttempts).coerceAtLeast(1))
                    }
                }
                VaultErrorCode.LOCKED_OUT -> {
                    val until = repo.lockoutUntil()
                    _lockoutUntil.value = until
                    UnlockResult.LockedOut(until)
                }
                else -> UnlockResult.Failure(localizeError(e))
            }
        }
    }

    suspend fun unlockWithRecovery(code: String, newPin: String): RecoveryResult {
        val epoch = sessionEpoch
        return try {
            val (list, info) = withContext(Dispatchers.Default) { repo.unlockWithRecovery(code, newPin) }
            _recoveryNotice.value = RecoveryNotice(info.code, fromRecovery = true)
            if (epoch != sessionEpoch) {
                withContext(Dispatchers.IO) { repo.lock() }
                clearSession()
                _route.value = Route.UNLOCK
                return RecoveryResult.Failure(s("err_locked"))
            }
            val st = withContext(Dispatchers.IO) { repo.stats() }
            _items.value = list.sortedByDescending { it.addedAt }
            _stats.value = st
            _homeError.value = null
            _homeLoading.value = false
            _viewerState.value = ViewerState.Empty
            _lockoutUntil.value = 0L
            _route.value = Route.HOME
            RecoveryResult.Success
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            RecoveryResult.Failure(localizeError(e))
        }
    }

    /* ── lock / auto-lock ──────────────────────────────── */

    private fun clearSession() {
        _items.value = emptyList()
        _stats.value = VaultStats()
        _viewerState.value = ViewerState.Empty
        _importState.value = null
        _homeError.value = null
        _homeLoading.value = false
        _lockoutUntil.value = repo.lockoutUntil()
    }

    fun lockNow() {
        if (!repo.isUnlocked() && _route.value !in AUTHENTICATED_ROUTES) {
            _route.value = Route.UNLOCK
            return
        }
        sessionEpoch++
        clearSession()
        _route.value = Route.UNLOCK
        viewModelScope.launch { withContext(Dispatchers.IO) { repo.lock() } }
    }

    /** Called from Activity.onStop when the app goes to background (not during SAF/share flows). */
    fun onHostStop() {
        sessionEpoch++
        val wasUnlocked = repo.isUnlocked() || _route.value in AUTHENTICATED_ROUTES
        if (!wasUnlocked) return
        clearSession()
        if (_route.value in AUTHENTICATED_ROUTES) _route.value = Route.UNLOCK
        else _route.value = Route.UNLOCK
        viewModelScope.launch { withContext(Dispatchers.IO) { repo.lock() } }
    }

    /* ── home / items ──────────────────────────────────── */

    fun refreshHome() {
        viewModelScope.launch { loadHomeData() }
    }

    private suspend fun loadHomeData() {
        val epoch = sessionEpoch
        _homeLoading.value = true
        _homeError.value = null
        try {
            val list = withContext(Dispatchers.IO) { repo.listItems() }
            val st = withContext(Dispatchers.IO) { repo.stats() }
            if (epoch != sessionEpoch) return
            _items.value = list
            _stats.value = st
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (epoch == sessionEpoch) _homeError.value = localizeError(e)
        } finally {
            _homeLoading.value = false
        }
    }

    private suspend fun reloadItemsAndStats() {
        val list = withContext(Dispatchers.IO) { repo.listItems() }
        val st = withContext(Dispatchers.IO) { repo.stats() }
        _items.value = list
        _stats.value = st
    }

    fun importUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        if (_importState.value != null) {
            showToast(s("import_title"), isError = false)
            return
        }
        val epoch = sessionEpoch
        viewModelScope.launch {
            _importState.value = ImportUiState(totalFiles = uris.size, currentName = "")
            val startedAt = System.currentTimeMillis()
            try {
                val outcome = withContext(Dispatchers.IO) {
                    repo.importDocuments(uris) { p ->
                        if (epoch == sessionEpoch) {
                            _importState.value = ImportUiState(
                                totalFiles = p.totalFiles,
                                doneFiles = p.doneFiles,
                                currentName = p.currentName,
                                fraction = p.fraction.coerceIn(0f, 1f),
                                bytesDone = p.bytesDone,
                                bytesTotal = p.bytesTotal
                            )
                        }
                    }
                }
                // Keep the sealing dialog visible briefly even for tiny files.
                val elapsed = System.currentTimeMillis() - startedAt
                if (elapsed < MIN_IMPORT_MS) delay(MIN_IMPORT_MS - elapsed)
                _importState.value = null
                if (epoch != sessionEpoch) return@launch
                reloadItemsAndStats()
                when {
                    outcome.ok > 0 && outcome.failed == 0 -> {
                        val msg = if (outcome.ok == 1) s("import_sealed_one") else f("import_sealed", outcome.ok)
                        showToast(msg)
                    }
                    outcome.ok > 0 -> {
                        val msg = f("import_sealed", outcome.ok) + " · " + s("import_partial") +
                            (outcome.errors.firstOrNull()?.let { ": $it" } ?: "")
                        showToast(msg, isError = true)
                    }
                    else -> {
                        val msg = s("import_failed") + ": " + (outcome.errors.firstOrNull() ?: s("err_unknown"))
                        showToast(msg, isError = true)
                    }
                }
            } catch (e: CancellationException) {
                _importState.value = null
                throw e
            } catch (e: Exception) {
                _importState.value = null
                if (epoch == sessionEpoch) showToast(localizeError(e), isError = true)
            }
        }
    }

    suspend fun renameItem(id: String, newName: String): String? {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return s("rename_empty")
        return try {
            withContext(Dispatchers.IO) { repo.rename(id, trimmed) }
            try {
                reloadItemsAndStats()
            } catch (_: Exception) {
            }
            null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            localizeError(e)
        }
    }

    fun deleteItem(id: String) {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { repo.delete(listOf(id)) }
                reloadItemsAndStats()
                showToast(s("deleted"))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                showToast(localizeError(e), isError = true)
            }
        }
    }

    /* ── viewer / share / export ───────────────────────── */

    fun openItem(item: VaultItem) {
        val epoch = sessionEpoch
        _viewerState.value = ViewerState.Loading(item)
        _route.value = Route.VIEWER
        viewModelScope.launch {
            try {
                val df = withContext(Dispatchers.IO) { repo.decryptToCache(item.id, toExports = false) }
                if (epoch != sessionEpoch) return@launch
                if (_route.value == Route.VIEWER) {
                    _viewerState.value = ViewerState.Ready(df.item, df.file)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (epoch == sessionEpoch && _route.value == Route.VIEWER) {
                    _viewerState.value = ViewerState.Error(item, localizeError(e))
                }
            }
        }
    }

    fun retryViewer() {
        val current = _viewerState.value
        val item = when (current) {
            is ViewerState.Error -> current.item
            is ViewerState.Loading -> current.item
            is ViewerState.Ready -> current.item
            else -> null
        } ?: return
        openItem(item)
    }

    fun closeViewer() {
        _viewerState.value = ViewerState.Empty
        _route.value = Route.HOME
    }

    fun exportTo(id: String, destination: Uri) {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { repo.exportTo(id, destination) }
                showToast(s("viewer_exported"))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                showToast(localizeError(e), isError = true)
            }
        }
    }

    fun exportFailed(message: String) {
        showToast(message, isError = true)
    }

    fun shareItem(id: String) {
        viewModelScope.launch {
            try {
                val df = withContext(Dispatchers.IO) { repo.decryptToCache(id, toExports = true) }
                val mime = df.item.mime.ifBlank { "application/octet-stream" }
                _shareRequests.emit(ShareRequest(df.file, mime, df.item.name))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                showToast(s("viewer_share_failed") + ": " + localizeError(e), isError = true)
            }
        }
    }

    fun shareFailed() {
        showToast(s("viewer_share_failed"), isError = true)
    }

    /* ── settings ──────────────────────────────────────── */

    fun openSettings() {
        _route.value = Route.SETTINGS
        viewModelScope.launch {
            try {
                _stats.value = withContext(Dispatchers.IO) { repo.stats() }
            } catch (_: Exception) {
            }
        }
    }

    fun closeSettings() {
        _route.value = Route.HOME
    }

    fun openChangePin() {
        _route.value = Route.CHANGE_PIN
    }

    fun closeChangePin() {
        _route.value = Route.HOME
    }

    suspend fun changePin(oldPin: String, newPin: String): ChangePinResult {
        return try {
            withContext(Dispatchers.Default) { repo.changePin(oldPin, newPin) }
            _route.value = Route.HOME
            showToast(s("change_pin_done"))
            ChangePinResult.Success
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            when ((e as? VaultException)?.code) {
                VaultErrorCode.WRONG_PIN -> ChangePinResult.WrongOld(s("err_incorrect_pin"))
                else -> ChangePinResult.Failure(localizeError(e))
            }
        }
    }

    fun clearCache() {
        viewModelScope.launch {
            try {
                val freed = withContext(Dispatchers.IO) { repo.clearCache() }
                try {
                    _stats.value = withContext(Dispatchers.IO) { repo.stats() }
                } catch (_: Exception) {
                }
                showToast(f("settings_clear_cache_done", formatBytes(freed)))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                showToast(localizeError(e), isError = true)
            }
        }
    }

    companion object {
        const val MAX_ATTEMPTS = 5
        private const val MIN_IMPORT_MS = 750L
        private val AUTHENTICATED_ROUTES = setOf(Route.HOME, Route.VIEWER, Route.SETTINGS, Route.CHANGE_PIN)
    }
}
