@file:OptIn(ExperimentalMaterial3Api::class)

package com.talon.vault.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.talon.vault.core.util.formatAddedAt
import com.talon.vault.core.util.formatBytes
import com.talon.vault.core.util.kindOfLabelKey
import com.talon.vault.domain.model.VaultItem
import com.talon.vault.domain.model.VaultKind
import com.talon.vault.ui.AppViewModel
import com.talon.vault.ui.components.BadgePill
import com.talon.vault.ui.components.IconCircle
import com.talon.vault.ui.components.SkeletonList
import com.talon.vault.ui.tr
import kotlinx.coroutines.launch

private enum class HomeFilter(val labelKey: String, val kind: VaultKind?) {
    ALL("filter_all", null),
    IMAGES("filter_images", VaultKind.IMAGE),
    VIDEOS("filter_videos", VaultKind.VIDEO),
    DOCS("filter_docs", VaultKind.DOC),
    AUDIO("filter_audio", VaultKind.AUDIO),
    OTHER("filter_other", VaultKind.OTHER)
}

@Composable
fun HomeScreen(vm: AppViewModel, onPickImport: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val vaultItems by vm.items.collectAsStateWithLifecycle()
    val stats by vm.stats.collectAsStateWithLifecycle()
    val loading by vm.homeLoading.collectAsStateWithLifecycle()
    val error by vm.homeError.collectAsStateWithLifecycle()

    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf(HomeFilter.ALL) }
    var sheetItem by remember { mutableStateOf<VaultItem?>(null) }
    var renameTarget by remember { mutableStateOf<VaultItem?>(null) }
    var deleteTarget by remember { mutableStateOf<VaultItem?>(null) }

    val filtered = remember(vaultItems, query, filter) {
        val q = query.trim()
        vaultItems.filter { item ->
            (filter.kind == null || item.kind == filter.kind) &&
                (q.isEmpty() || item.name.contains(q, ignoreCase = true) || item.mime.contains(q, ignoreCase = true))
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
        containerColor = scheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = tr("home_title"),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = scheme.background,
                    scrolledContainerColor = scheme.background,
                    titleContentColor = scheme.onBackground,
                    actionIconContentColor = scheme.onSurfaceVariant
                ),
                actions = {
                    IconButton(onClick = { vm.lockNow() }) {
                        Icon(Icons.Rounded.Lock, contentDescription = tr("home_lock"))
                    }
                    IconButton(onClick = { vm.openSettings() }) {
                        Icon(Icons.Rounded.Settings, contentDescription = tr("home_settings"))
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onPickImport,
                containerColor = scheme.primary,
                contentColor = scheme.onPrimary,
                shape = RoundedCornerShape(18.dp),
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text(tr("home_add"), fontWeight = FontWeight.SemiBold) }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            BadgePill(
                text = tr("home_offline_badge"),
                leading = {
                    Icon(
                        imageVector = Icons.Rounded.CloudOff,
                        contentDescription = null,
                        tint = scheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                }
            )
            Spacer(Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile(
                    modifier = Modifier.weight(1f),
                    value = stats.count.toString(),
                    label = tr("stat_files"),
                    icon = Icons.Rounded.FolderOpen
                )
                StatTile(
                    modifier = Modifier.weight(1f),
                    value = formatBytes(stats.totalBytes),
                    label = tr("home_sealed_size"),
                    icon = Icons.Rounded.Lock
                )
            }
            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text(tr("home_search")) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = tr("action_cancel"))
                        }
                    }
                },
                shape = RoundedCornerShape(16.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = scheme.primary,
                    unfocusedBorderColor = scheme.outlineVariant,
                    focusedContainerColor = scheme.surfaceContainerLow,
                    unfocusedContainerColor = scheme.surfaceContainerLow
                )
            )
            Spacer(Modifier.height(10.dp))

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(HomeFilter.entries) { f ->
                    val selected = filter == f
                    FilterChip(
                        selected = selected,
                        onClick = { filter = f },
                        label = { Text(tr(f.labelKey)) },
                        shape = RoundedCornerShape(50),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = scheme.surfaceContainerLow,
                            labelColor = scheme.onSurfaceVariant,
                            selectedContainerColor = scheme.primary,
                            selectedLabelColor = scheme.onPrimary
                        )
                    )
                }
            }
            Spacer(Modifier.height(10.dp))

            Box(modifier = Modifier.fillMaxSize()) {
                when {
                    loading && vaultItems.isEmpty() -> {
                        Column {
                            Text(
                                text = tr("home_loading"),
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant
                            )
                            SkeletonList(count = 5)
                        }
                    }
                    error != null && vaultItems.isEmpty() -> {
                        HomeErrorState(message = error ?: "", onRetry = { vm.refreshHome() })
                    }
                    vaultItems.isEmpty() -> {
                        HomeEmptyState(isSearch = false)
                    }
                    filtered.isEmpty() -> {
                        HomeEmptyState(isSearch = true)
                    }
                    else -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(top = 2.dp, bottom = 112.dp)
                        ) {
                            items(filtered, key = { it.id }) { item ->
                                FileCard(
                                    item = item,
                                    onClick = { vm.openItem(item) },
                                    onMore = { sheetItem = item }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    sheetItem?.let { item ->
        ItemActionSheet(
            item = item,
            onDismiss = { sheetItem = null },
            onOpen = {
                sheetItem = null
                vm.openItem(item)
            },
            onShare = {
                sheetItem = null
                vm.shareItem(item.id)
            },
            onRename = {
                sheetItem = null
                renameTarget = item
            },
            onDelete = {
                sheetItem = null
                deleteTarget = item
            }
        )
    }

    renameTarget?.let { item ->
        RenameDialog(
            item = item,
            onDismiss = { renameTarget = null },
            onRename = { newName -> vm.renameItem(item.id, newName) }
        )
    }

    deleteTarget?.let { item ->
        DeleteDialog(
            item = item,
            onDismiss = { deleteTarget = null },
            onConfirm = {
                deleteTarget = null
                vm.deleteItem(item.id)
            }
        )
    }
}

@Composable
private fun StatTile(modifier: Modifier, value: String, label: String, icon: ImageVector) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = scheme.surfaceContainerLow,
        border = BorderStroke(1.dp, scheme.outlineVariant)
    ) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(icon, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(15.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = scheme.onBackground,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun kindTint(kind: VaultKind): Color {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return when (kind) {
        VaultKind.IMAGE -> if (dark) Color(0xFFFF7A86) else Color(0xFFD91F33)
        VaultKind.VIDEO -> if (dark) Color(0xFFB39DFF) else Color(0xFF6A4FD8)
        VaultKind.AUDIO -> if (dark) Color(0xFF5CDBA4) else Color(0xFF158A5B)
        VaultKind.DOC -> if (dark) Color(0xFF7CB8FF) else Color(0xFF2668C7)
        VaultKind.OTHER -> if (dark) Color(0xFFA9B0BE) else Color(0xFF5A6070)
    }
}

@Composable
fun kindIcon(kind: VaultKind): ImageVector = when (kind) {
    VaultKind.IMAGE -> Icons.Rounded.Image
    VaultKind.VIDEO -> Icons.Rounded.Videocam
    VaultKind.AUDIO -> Icons.Rounded.Audiotrack
    VaultKind.DOC -> Icons.Rounded.Description
    VaultKind.OTHER -> Icons.Rounded.InsertDriveFile
}

@Composable
fun KindBadge(kind: VaultKind, size: Int = 48, corner: Int = 14, iconSize: Int = 24) {
    val tint = kindTint(kind)
    Box(
        modifier = Modifier
            .size(size.dp)
            .clip(RoundedCornerShape(corner.dp))
            .background(tint.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = kindIcon(kind),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(iconSize.dp)
        )
    }
}

@Composable
private fun FileCard(item: VaultItem, onClick: () -> Unit, onMore: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(18.dp)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = scheme.surfaceContainerLow,
        border = BorderStroke(1.dp, scheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            KindBadge(item.kind)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = tr(kindOfLabelKey(item.kind)) + " · " + formatBytes(item.size) + " · " + formatAddedAt(item.addedAt),
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onMore) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = tr("action_options"),
                    tint = scheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun HomeEmptyState(isSearch: Boolean) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        IconCircle(
            icon = if (isSearch) Icons.Rounded.Search else Icons.Rounded.FolderOpen,
            size = 88.dp,
            iconSize = 38.dp,
            container = scheme.surfaceContainerHigh,
            tint = scheme.onSurfaceVariant
        )
        Spacer(Modifier.height(18.dp))
        Text(
            text = if (isSearch) tr("home_no_results") else tr("home_empty_title"),
            style = MaterialTheme.typography.titleMedium,
            color = scheme.onBackground,
            textAlign = TextAlign.Center
        )
        if (!isSearch) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = tr("home_empty_body"),
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
        Spacer(Modifier.height(96.dp))
    }
}

@Composable
private fun HomeErrorState(message: String, onRetry: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        IconCircle(
            icon = Icons.Rounded.ErrorOutline,
            size = 84.dp,
            iconSize = 38.dp,
            container = scheme.errorContainer.copy(alpha = 0.5f),
            tint = scheme.error
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = tr("home_load_failed"),
            style = MaterialTheme.typography.titleMedium,
            color = scheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = scheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(18.dp))
        Button(
            onClick = onRetry,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = scheme.primary, contentColor = scheme.onPrimary)
        ) {
            Text(tr("action_retry"))
        }
        Spacer(Modifier.height(72.dp))
    }
}

@Composable
private fun ItemActionSheet(
    item: VaultItem,
    onDismiss: () -> Unit,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = scheme.surfaceContainer,
        contentColor = scheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                KindBadge(item.kind, size = 52, corner = 16, iconSize = 26)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = scheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = tr(kindOfLabelKey(item.kind)) + " · " + formatBytes(item.size),
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = scheme.outlineVariant)
            Spacer(Modifier.height(6.dp))
            SheetAction(Icons.Rounded.Visibility, tr("action_open"), scheme.onSurface, onOpen)
            SheetAction(Icons.Rounded.Share, tr("action_share"), scheme.onSurface, onShare)
            SheetAction(Icons.Rounded.Edit, tr("action_rename"), scheme.onSurface, onRename)
            SheetAction(Icons.Rounded.DeleteOutline, tr("action_delete"), scheme.error, onDelete)
        }
    }
}

@Composable
private fun SheetAction(icon: ImageVector, label: String, tint: Color, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(16.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, color = tint)
    }
}

@Composable
private fun RenameDialog(
    item: VaultItem,
    onDismiss: () -> Unit,
    onRename: suspend (String) -> String?
) {
    val scheme = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf(item.name) }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        containerColor = scheme.surfaceContainerHigh,
        title = { Text(tr("rename_title")) },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        if (error != null) error = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    enabled = !busy,
                    label = { Text(tr("rename_label")) },
                    isError = error != null,
                    shape = RoundedCornerShape(12.dp)
                )
                if (error != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(error ?: "", color = scheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !busy,
                onClick = {
                    busy = true
                    scope.launch {
                        val failure = onRename(name)
                        busy = false
                        if (failure == null) {
                            onDismiss()
                        } else {
                            error = failure
                        }
                    }
                }
            ) { Text(tr("action_save")) }
        },
        dismissButton = {
            TextButton(enabled = !busy, onClick = onDismiss) { Text(tr("action_cancel")) }
        }
    )
}

@Composable
private fun DeleteDialog(item: VaultItem, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = scheme.surfaceContainerHigh,
        title = { Text(tr("delete_title")) },
        text = { Text(tr("delete_body", item.name)) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(tr("action_delete"), color = scheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(tr("action_cancel")) }
        }
    )
}
