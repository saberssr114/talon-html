package com.talon.vault

import android.app.Activity
import android.content.ClipData
import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.FileProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.talon.vault.domain.model.VaultItem
import com.talon.vault.ui.AppViewModel
import com.talon.vault.ui.ShareRequest
import com.talon.vault.ui.TalonRoot
import kotlinx.coroutines.launch

/**
 * Single-activity host. No permissions are requested: file import/export uses the system
 * Storage Access Framework (per-document grants), and sharing uses a FileProvider URI.
 */
class MainActivity : ComponentActivity() {

    /** True while a system picker or share chooser is in front, so onStop must not auto-lock. */
    private var externalFlow = false
    private var pendingExportId: String? = null

    private val viewModel: AppViewModel by viewModels {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val container = (application as TalonApp).container
                return AppViewModel(application, container.settings, container.vault) as T
            }
        }
    }

    private val importLauncher =
        registerForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
            externalFlow = false
            if (!uris.isNullOrEmpty()) viewModel.importUris(uris)
        }

    private val exportLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            externalFlow = false
            val id = pendingExportId
            pendingExportId = null
            val destination = if (result.resultCode == Activity.RESULT_OK) result.data?.data else null
            if (id != null && destination != null) viewModel.exportTo(id, destination)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Screenshots / recents thumbnails are blocked for the vault UI.
        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )
        enableEdgeToEdge()

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.shareRequests.collect { request -> launchShare(request) }
            }
        }

        setContent {
            TalonRoot(
                vm = viewModel,
                onPickImport = { launchImportPicker() },
                onRequestExport = { item -> launchExportPicker(item) }
            )
        }
    }

    override fun onResume() {
        super.onResume()
        // Once back in our own UI, the next background transition must auto-lock again.
        externalFlow = false
    }

    override fun onStop() {
        super.onStop()
        if (!externalFlow && !isChangingConfigurations) {
            viewModel.onHostStop()
        }
    }

    /* ── system file pickers (SAF, no storage permission needed) ── */

    private fun launchImportPicker() {
        try {
            externalFlow = true
            importLauncher.launch(arrayOf("*/*"))
        } catch (e: Exception) {
            externalFlow = false
            viewModel.exportFailed(e.localizedMessage ?: "File picker unavailable")
        }
    }

    private fun launchExportPicker(item: VaultItem) {
        try {
            pendingExportId = item.id
            externalFlow = true
            val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = item.mime.ifBlank { "application/octet-stream" }
                putExtra(Intent.EXTRA_TITLE, item.name)
            }
            exportLauncher.launch(intent)
        } catch (e: Exception) {
            pendingExportId = null
            externalFlow = false
            viewModel.exportFailed(e.localizedMessage ?: "Could not start export")
        }
    }

    /* ── share a decrypted copy through FileProvider ── */

    private fun launchShare(request: ShareRequest) {
        try {
            val uri = FileProvider.getUriForFile(
                this,
                "$packageName.fileprovider",
                request.file
            )
            val send = Intent(Intent.ACTION_SEND).apply {
                type = request.mime.ifBlank { "application/octet-stream" }
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, request.name)
                clipData = ClipData.newUri(contentResolver, request.name, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            externalFlow = true
            startActivity(Intent.createChooser(send, null))
        } catch (e: Exception) {
            externalFlow = false
            viewModel.shareFailed()
        }
    }
}
