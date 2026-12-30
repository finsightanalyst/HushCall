package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.LayersClear
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.PhoneDisabled
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.AlertAction
import com.example.data.local.AlertSource
import com.example.data.local.InterceptedAlertEntity
import com.example.data.local.NumberListType
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalHushCallExtras
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun formatRelativeTime(timestamp: Long): String {
    val diff = System.currentTimeMillis() - timestamp
    return when {
        diff < 60_000L -> "Just now"
        diff < 3_600_000L -> "${diff / 60_000L}m ago"
        diff < 86_400_000L -> "${diff / 3_600_000L}h ago"
        else -> SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()).format(Date(timestamp))
    }
}

fun formatExactTime(timestamp: Long): String =
    SimpleDateFormat("dd MMM yyyy • HH:mm:ss", Locale.getDefault()).format(Date(timestamp))

@Composable
fun CarrierBadge(carrier: String, modifier: Modifier = Modifier) {
    val extras = LocalHushCallExtras.current
    val (bg, fg) = when (carrier.lowercase(Locale.ROOT)) {
        "airtel" -> extras.dangerContainer to extras.danger
        "jio" -> extras.infoContainer to extras.info
        "vi" -> extras.warningContainer to extras.warning
        "bsnl" -> extras.successContainer to extras.success
        "self-test" -> extras.infoContainer to extras.info
        else -> MaterialTheme.colorScheme.surfaceContainerHigh to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(6.dp)
    ) {
        Text(
            text = carrier.uppercase(Locale.ROOT),
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun ActionStatusPill(action: AlertAction, modifier: Modifier = Modifier) {
    val extras = LocalHushCallExtras.current
    val (bg, fg) = when (action) {
        AlertAction.DISMISSED, AlertAction.SILENCED -> extras.successContainer to extras.success
        AlertAction.REJECTED -> extras.dangerContainer to extras.danger
        AlertAction.TRUSTED_SKIPPED -> extras.infoContainer to extras.info
        AlertAction.LOGGED_ONLY -> extras.warningContainer to extras.warning
    }
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(999.dp)
    ) {
        Text(
            text = action.label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

fun sourceIcon(source: AlertSource): ImageVector = when (source) {
    AlertSource.OVERLAY -> Icons.Outlined.LayersClear
    AlertSource.NOTIFICATION -> Icons.Outlined.NotificationsOff
    AlertSource.PRE_RING -> Icons.Outlined.PhoneDisabled
}

@Composable
fun AlertLogCard(
    alert: InterceptedAlertEntity,
    isBlocked: Boolean,
    isTrusted: Boolean,
    showQuickActions: Boolean,
    onClick: () -> Unit,
    onToggleBlock: () -> Unit,
    onToggleTrust: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extras = LocalHushCallExtras.current
    val hasNumber = alert.phoneNumber.isNotBlank() && !alert.phoneNumber.equals("Unknown", ignoreCase = true)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("alert_log_card_${alert.id}"),
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, extras.cardBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(
                            if (isBlocked || alert.actionTaken == AlertAction.REJECTED) {
                                extras.dangerContainer
                            } else {
                                extras.successContainer
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = sourceIcon(alert.source),
                        contentDescription = alert.source.label,
                        tint = if (isBlocked || alert.actionTaken == AlertAction.REJECTED) {
                            extras.danger
                        } else {
                            extras.success
                        },
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = alert.phoneNumber,
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        CarrierBadge(carrier = alert.carrier)
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${alert.source.label} • ${formatRelativeTime(alert.timestamp)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
                ActionStatusPill(action = alert.actionTaken)
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = alert.rawSnippet.ifBlank { alert.displayTitle },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (showQuickActions && hasNumber) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onToggleBlock,
                        border = BorderStroke(
                            1.dp,
                            if (isBlocked) extras.danger else extras.cardBorder
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = if (isBlocked) extras.danger else MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier.testTag("log_block_btn_${alert.id}")
                    ) {
                        Icon(
                            imageVector = if (isBlocked) Icons.Rounded.Block else Icons.Outlined.Block,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(if (isBlocked) R.string.action_unblock else R.string.action_block),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    OutlinedButton(
                        onClick = onToggleTrust,
                        border = BorderStroke(
                            1.dp,
                            if (isTrusted) extras.info else extras.cardBorder
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = if (isTrusted) extras.info else MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier.testTag("log_trust_btn_${alert.id}")
                    ) {
                        Icon(
                            imageVector = if (isTrusted) Icons.Rounded.VerifiedUser else Icons.Outlined.VerifiedUser,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(if (isTrusted) R.string.action_untrust else R.string.action_trust),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun QuietEmptyState(
    title: String,
    subtitle: String,
    showIllustration: Boolean = true,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_quiet_calm_1798540565120)
    } else null

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (showIllustration) {
            AsyncImage(
                model = R.drawable.img_quiet_calm_1798540565120,
                contentDescription = title,
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth(0.72f)
                    .aspectRatio(4f / 3f)
                    .clip(MaterialTheme.shapes.large)
            )
            Spacer(modifier = Modifier.height(18.dp))
        } else {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            Spacer(modifier = Modifier.height(16.dp))
            Button(onClick = onAction, modifier = Modifier.testTag("empty_state_action_btn")) {
                Text(actionLabel)
            }
        }
    }
}

@Composable
fun RestrictedSettingsDialog(
    onOpenAppInfo: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Outlined.Security,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = stringResource(R.string.restricted_title),
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Text(
                text = stringResource(R.string.restricted_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            Button(
                onClick = onOpenAppInfo,
                modifier = Modifier.testTag("restricted_open_app_info_btn")
            ) {
                Text(stringResource(R.string.restricted_open))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("restricted_close_btn")
            ) {
                Text(stringResource(R.string.restricted_close))
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlertDetailSheet(
    alert: InterceptedAlertEntity,
    isBlocked: Boolean,
    isTrusted: Boolean,
    onDismiss: () -> Unit,
    onCopyNumber: (String) -> Unit,
    onToggleBlock: () -> Unit,
    onToggleTrust: () -> Unit,
    onDelete: () -> Unit
) {
    val extras = LocalHushCallExtras.current
    val hasNumber = alert.phoneNumber.isNotBlank() && !alert.phoneNumber.equals("Unknown", ignoreCase = true)

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = alert.phoneNumber,
                        style = MaterialTheme.typography.headlineSmall.copy(fontFamily = JetBrainsMono),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CarrierBadge(carrier = alert.carrier)
                        ActionStatusPill(action = alert.actionTaken)
                    }
                }
                if (hasNumber) {
                    IconButton(
                        onClick = { onCopyNumber(alert.phoneNumber) },
                        modifier = Modifier.testTag("sheet_copy_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = stringResource(R.string.action_copy)
                        )
                    }
                }
                IconButton(
                    onClick = {
                        onDelete()
                        onDismiss()
                    },
                    modifier = Modifier.testTag("sheet_delete_btn")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = stringResource(R.string.action_delete),
                        tint = extras.danger
                    )
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DetailMetaRow("Title", alert.displayTitle)
                    DetailMetaRow("Captured", formatExactTime(alert.timestamp))
                    DetailMetaRow("Source", alert.source.label)
                    DetailMetaRow("Matched Rule", alert.matchedRule)
                    DetailMetaRow("Package", alert.packageName, mono = true)
                    if (alert.rawSnippet.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Alert Snippet",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = alert.rawSnippet,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            if (hasNumber) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onToggleBlock,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isBlocked) MaterialTheme.colorScheme.surfaceContainerHigh else extras.danger,
                            contentColor = if (isBlocked) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onError
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("sheet_block_btn")
                    ) {
                        Icon(Icons.Outlined.Block, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(if (isBlocked) R.string.action_unblock else R.string.action_block))
                    }
                    OutlinedButton(
                        onClick = onToggleTrust,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("sheet_trust_btn")
                    ) {
                        Icon(Icons.Outlined.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(if (isTrusted) R.string.action_untrust else R.string.action_trust))
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailMetaRow(label: String, value: String, mono: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(96.dp)
        )
        Text(
            text = value,
            style = if (mono) MaterialTheme.typography.labelMedium else MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun AddNumberDialog(
    initialListType: NumberListType,
    onDismiss: () -> Unit,
    onSave: (phone: String, label: String, carrier: String, listType: NumberListType, blockPreRing: Boolean) -> Unit
) {
    var phone by remember { mutableStateOf("") }
    var label by remember { mutableStateOf("") }
    var carrier by remember { mutableStateOf("Telemarketer") }
    var listType by remember { mutableStateOf(initialListType) }
    var blockPreRing by remember { mutableStateOf(initialListType == NumberListType.BLOCKED) }

    val carriers = listOf("Telemarketer", "Airtel", "Jio", "Vi", "BSNL")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (listType == NumberListType.BLOCKED) "Block Number or Prefix" else "Add Trusted Number",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone number or prefix (e.g. 140)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_phone_input")
                )
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Note (optional)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_label_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = listType == NumberListType.BLOCKED,
                        onClick = {
                            listType = NumberListType.BLOCKED
                            blockPreRing = true
                        },
                        label = { Text("Block") }
                    )
                    FilterChip(
                        selected = listType == NumberListType.TRUSTED,
                        onClick = {
                            listType = NumberListType.TRUSTED
                            blockPreRing = false
                        },
                        label = { Text("Trust") }
                    )
                }
                if (listType == NumberListType.BLOCKED) {
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        carriers.forEach { c ->
                            FilterChip(
                                selected = carrier == c,
                                onClick = { carrier = c },
                                label = { Text(c, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Reject before ringing", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = blockPreRing, onCheckedChange = { blockPreRing = it })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = phone.any { it.isDigit() },
                onClick = {
                    onSave(phone, label, carrier, listType, blockPreRing)
                    onDismiss()
                },
                modifier = Modifier.testTag("dialog_save_number_btn")
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@Composable
fun AddKeywordDialog(
    onDismiss: () -> Unit,
    onSave: (keyword: String, category: String, carrierScope: String) -> Unit
) {
    var keyword by remember { mutableStateOf("") }
    var carrierScope by remember { mutableStateOf("All") }
    val scopes = listOf("All", "Airtel", "Jio", "Vi", "BSNL")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Detection Keyword", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = keyword,
                    onValueChange = { keyword = it },
                    label = { Text("Alert phrase (e.g. suspected spam)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_keyword_input")
                )
                Text("Carrier scope", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    scopes.forEach { scope ->
                        FilterChip(
                            selected = carrierScope == scope,
                            onClick = { carrierScope = scope },
                            label = { Text(scope) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = keyword.trim().length >= 3,
                onClick = {
                    onSave(keyword.trim(), "Custom", carrierScope)
                    onDismiss()
                },
                modifier = Modifier.testTag("dialog_save_keyword_btn")
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}
