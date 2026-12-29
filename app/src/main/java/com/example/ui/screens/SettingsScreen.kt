package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ThemeMode
import com.example.ui.HushCallUiState
import com.example.ui.theme.LocalHushCallExtras

@Composable
fun SettingsScreen(
    uiState: HushCallUiState,
    onDismissOverlaysChange: (Boolean) -> Unit,
    onSilenceNotificationsChange: (Boolean) -> Unit,
    onAutoBackFallbackChange: (Boolean) -> Unit,
    onRespectAllowlistChange: (Boolean) -> Unit,
    onHapticChange: (Boolean) -> Unit,
    onBlock140Change: (Boolean) -> Unit,
    onBlock160Change: (Boolean) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onExportCsv: () -> Unit,
    onShowDisclosure: () -> Unit,
    onClearAllLogs: () -> Unit,
    modifier: Modifier = Modifier
) {
    val settings = uiState.settings
    val extras = LocalHushCallExtras.current
    var showClearConfirm by remember { mutableStateOf(false) }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text(stringResource(R.string.logs_clear_title)) },
            text = { Text(stringResource(R.string.logs_clear_body)) },
            confirmButton = {
                Button(
                    onClick = {
                        onClearAllLogs()
                        showClearConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = extras.danger)
                ) {
                    Text(stringResource(R.string.action_clear))
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            item {
                Surface(
                    color = extras.successContainer,
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, extras.success.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(extras.success.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = null,
                                tint = extras.success,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.settings_privacy_badge),
                                style = MaterialTheme.typography.titleSmall,
                                color = extras.success
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.settings_privacy_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            item {
                SettingsGroup(title = stringResource(R.string.settings_group_behavior)) {
                    ToggleRow(
                        title = stringResource(R.string.pref_dismiss_overlays),
                        description = stringResource(R.string.pref_dismiss_overlays_desc),
                        checked = settings.dismissOverlaysEnabled,
                        onCheckedChange = onDismissOverlaysChange,
                        testTag = "pref_dismiss_overlays"
                    )
                    HorizontalDivider(color = extras.cardBorder)
                    ToggleRow(
                        title = stringResource(R.string.pref_silence_notifications),
                        description = stringResource(R.string.pref_silence_notifications_desc),
                        checked = settings.silenceNotificationsEnabled,
                        onCheckedChange = onSilenceNotificationsChange,
                        testTag = "pref_silence_notifications"
                    )
                    HorizontalDivider(color = extras.cardBorder)
                    ToggleRow(
                        title = stringResource(R.string.pref_back_fallback),
                        description = stringResource(R.string.pref_back_fallback_desc),
                        checked = settings.autoBackFallbackEnabled,
                        onCheckedChange = onAutoBackFallbackChange,
                        testTag = "pref_back_fallback"
                    )
                    HorizontalDivider(color = extras.cardBorder)
                    ToggleRow(
                        title = stringResource(R.string.pref_respect_allowlist),
                        description = stringResource(R.string.pref_respect_allowlist_desc),
                        checked = settings.respectAllowlist,
                        onCheckedChange = onRespectAllowlistChange,
                        testTag = "pref_respect_allowlist"
                    )
                    HorizontalDivider(color = extras.cardBorder)
                    ToggleRow(
                        title = stringResource(R.string.pref_haptic),
                        description = stringResource(R.string.pref_haptic_desc),
                        checked = settings.hapticFeedbackOnIntercept,
                        onCheckedChange = onHapticChange,
                        testTag = "pref_haptic"
                    )
                }
            }

            item {
                SettingsGroup(title = stringResource(R.string.settings_group_prefixes)) {
                    ToggleRow(
                        title = stringResource(R.string.pref_block_140),
                        description = stringResource(R.string.pref_block_140_desc),
                        checked = settings.preRingBlock140Enabled,
                        onCheckedChange = onBlock140Change,
                        testTag = "pref_block_140"
                    )
                    HorizontalDivider(color = extras.cardBorder)
                    ToggleRow(
                        title = stringResource(R.string.pref_block_160),
                        description = stringResource(R.string.pref_block_160_desc),
                        checked = settings.preRingBlock160Enabled,
                        onCheckedChange = onBlock160Change,
                        testTag = "pref_block_160"
                    )
                }
            }

            item {
                SettingsGroup(title = stringResource(R.string.settings_group_appearance)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = settings.themeMode == mode,
                                onClick = { onThemeModeChange(mode) },
                                label = { Text(mode.label) },
                                modifier = Modifier.testTag("theme_chip_${mode.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            item {
                SettingsGroup(title = stringResource(R.string.settings_group_data)) {
                    ActionRow(
                        icon = Icons.Outlined.FileDownload,
                        title = stringResource(R.string.action_export),
                        description = "Share all ${uiState.allAlerts.size} local alert logs via CSV",
                        onClick = onExportCsv,
                        testTag = "settings_export_csv"
                    )
                    HorizontalDivider(color = extras.cardBorder)
                    ActionRow(
                        icon = Icons.Outlined.Policy,
                        title = "Accessibility Disclosure",
                        description = "Review what HushCall accesses and why",
                        onClick = onShowDisclosure,
                        testTag = "settings_show_disclosure"
                    )
                    HorizontalDivider(color = extras.cardBorder)
                    ActionRow(
                        icon = Icons.Outlined.DeleteSweep,
                        title = "Clear All Intercept Logs",
                        description = "Keeps your blocklist, trusted numbers & keywords intact",
                        onClick = { showClearConfirm = true },
                        isDanger = true,
                        testTag = "settings_clear_logs"
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsGroup(
    title: String,
    content: @Composable () -> Unit
) {
    val extras = LocalHushCallExtras.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp)
        )
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = MaterialTheme.shapes.large,
            border = BorderStroke(1.dp, extras.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                content()
            }
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun ActionRow(
    icon: ImageVector,
    title: String,
    description: String,
    onClick: () -> Unit,
    isDanger: Boolean = false,
    testTag: String
) {
    val extras = LocalHushCallExtras.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (isDanger) extras.danger else MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = if (isDanger) extras.danger else MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
