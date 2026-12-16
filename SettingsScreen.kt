@file:OptIn(ExperimentalMaterial3Api::class)

package com.talon.vault.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockReset
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.talon.vault.BuildConfig
import com.talon.vault.core.util.formatBytes
import com.talon.vault.domain.model.Language
import com.talon.vault.domain.model.ThemeMode
import com.talon.vault.ui.AppViewModel
import com.talon.vault.ui.components.TalonLogo
import com.talon.vault.ui.tr

@Composable
fun SettingsScreen(vm: AppViewModel) {
    val scheme = MaterialTheme.colorScheme
    val stats by vm.stats.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    var confirmClear by remember { mutableStateOf(false) }

    BackHandler { vm.closeSettings() }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = scheme.background,
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = { vm.closeSettings() }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = tr("action_back")
                        )
                    }
                },
                title = {
                    Text(
                        text = tr("settings_title"),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = scheme.background,
                    scrolledContainerColor = scheme.background,
                    titleContentColor = scheme.onBackground,
                    navigationIconContentColor = scheme.onBackground
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            SectionLabel(tr("settings_security"))
            SettingsCard {
                SettingsRow(
                    icon = Icons.Rounded.LockReset,
                    title = tr("settings_change_pin"),
                    subtitle = tr("settings_change_pin_sub"),
                    onClick = { vm.openChangePin() }
                )
                CardDivider()
                SettingsRow(
                    icon = Icons.Rounded.Lock,
                    title = tr("settings_lock_now"),
                    subtitle = tr("settings_lock_now_sub"),
                    onClick = { vm.lockNow() }
                )
            }

            SectionLabel(tr("settings_appearance"))
            SettingsCard {
                Column(Modifier.padding(14.dp)) {
                    Text(
                        text = tr("settings_theme"),
                        style = MaterialTheme.typography.titleSmall,
                        color = scheme.onSurface
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { mode ->
                            ChoicePill(
                                label = tr(themeLabelKey(mode)),
                                selected = settings.theme == mode,
                                onClick = { vm.setTheme(mode) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    Text(
                        text = tr("settings_language"),
                        style = MaterialTheme.typography.titleSmall,
                        color = scheme.onSurface
                    )
                    Spacer(Modifier.height(10.dp))
                    val languages = Language.entries
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        languages.take(2).forEach { language ->
                            ChoicePill(
                                label = language.nativeName,
                                selected = settings.language == language,
                                onClick = { vm.setLanguage(language) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        languages.drop(2).forEach { language ->
                            ChoicePill(
                                label = language.nativeName,
                                selected = settings.language == language,
                                onClick = { vm.setLanguage(language) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            SectionLabel(tr("settings_storage"))
            SettingsCard {
                Column(Modifier.padding(14.dp)) {
                    InfoRow(label = tr("settings_storage_used"), value = formatBytes(stats.totalBytes))
                    Spacer(Modifier.height(8.dp))
                    InfoRow(label = tr("settings_storage_cache"), value = formatBytes(stats.cacheBytes))
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = tr("settings_storage_note"),
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant
                    )
                }
                CardDivider()
                SettingsRow(
                    icon = Icons.Rounded.DeleteOutline,
                    title = tr("settings_clear_cache"),
                    subtitle = tr("settings_clear_cache_sub"),
                    onClick = { confirmClear = true }
                )
            }

            SectionLabel(tr("settings_about"))
            SettingsCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    TalonLogo(size = 64.dp)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Talon",
                        style = MaterialTheme.typography.titleMedium,
                        color = scheme.onSurface
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = tr("settings_about_version", BuildConfig.VERSION_NAME),
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = tr("settings_about_privacy"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = tr("settings_about_crypto"),
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
            Spacer(Modifier.height(28.dp))
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            containerColor = scheme.surfaceContainerHigh,
            title = { Text(tr("settings_clear_cache_confirm_title")) },
            text = { Text(tr("settings_clear_cache_confirm_body")) },
            confirmButton = {
                TextButton(onClick = {
                    confirmClear = false
                    vm.clearCache()
                }) { Text(tr("settings_clear")) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text(tr("action_cancel")) }
            }
        )
    }
}

private fun themeLabelKey(mode: ThemeMode): String = when (mode) {
    ThemeMode.SYSTEM -> "settings_theme_system"
    ThemeMode.DARK -> "settings_theme_dark"
    ThemeMode.LIGHT -> "settings_theme_light"
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 4.dp, top = 18.dp, bottom = 8.dp)
    )
}

@Composable
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = scheme.surfaceContainerLow,
        border = BorderStroke(1.dp, scheme.outlineVariant)
    ) {
        Column(content = content)
    }
}

@Composable
private fun CardDivider() {
    HorizontalDivider(
        color = MaterialTheme.colorScheme.outlineVariant,
        modifier = Modifier.padding(horizontal = 14.dp)
    )
}

@Composable
private fun SettingsRow(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(scheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(21.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = scheme.onSurface
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = scheme.onSurfaceVariant.copy(alpha = 0.6f),
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
        Text(text = value, style = MaterialTheme.typography.titleSmall, color = scheme.onSurface)
    }
}

@Composable
private fun ChoicePill(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val bg: Color = if (selected) scheme.primary else scheme.surfaceContainerHigh
    val fg: Color = if (selected) scheme.onPrimary else scheme.onSurfaceVariant
    Box(
        modifier = modifier
            .height(42.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
