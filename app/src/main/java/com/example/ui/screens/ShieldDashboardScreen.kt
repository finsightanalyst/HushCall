package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.PhoneDisabled
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.InterceptedAlertEntity
import com.example.ui.HushCallUiState
import com.example.ui.components.AlertLogCard
import com.example.ui.components.QuietEmptyState
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalHushCallExtras

@Composable
fun ShieldDashboardScreen(
    uiState: HushCallUiState,
    onToggleMasterShield: (Boolean) -> Unit,
    onOpenNotificationListener: () -> Unit,
    onRequestCallScreening: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onRunSelfTest: () -> Unit,
    onOpenAddNumber: () -> Unit,
    onNavigateToLogs: () -> Unit,
    onAlertClick: (InterceptedAlertEntity) -> Unit,
    onToggleBlock: (InterceptedAlertEntity, Boolean) -> Unit,
    onToggleTrust: (InterceptedAlertEntity, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val extras = LocalHushCallExtras.current
    val guards = uiState.guardStatus
    val masterOn = uiState.settings.masterShieldEnabled
    val coreTotal = if (guards.callScreeningSupported) 2 else 1
    val coreArmedCount = buildList {
        add(guards.notificationListenerEnabled)
        if (guards.callScreeningSupported) add(guards.callScreeningHeld)
    }.count { it }
    val isFullyArmed = masterOn && coreArmedCount == coreTotal

    val blockedSet = uiState.blockedNumbers.map { it.phoneNumber }.toSet()
    val trustedSet = uiState.trustedNumbers.map { it.phoneNumber }.toSet()

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                BrandTopRow(
                    isFullyArmed = isFullyArmed,
                    masterOn = masterOn,
                    coreArmedCount = coreArmedCount,
                    coreTotal = coreTotal
                )
            }

            item {
                HeroShieldCard(
                    masterOn = masterOn,
                    coreArmedCount = coreArmedCount,
                    coreTotal = coreTotal,
                    isFullyArmed = isFullyArmed,
                    onToggleMasterShield = onToggleMasterShield
                )
            }

            item {
                MetricsStrip(
                    todayCount = uiState.metrics.caughtToday,
                    preRingCount = uiState.metrics.preRingBlocked,
                    silencedCount = uiState.metrics.alertsSilenced,
                    blockedCount = uiState.metrics.blockedNumbersCount
                )
            }

            item {
                SectionHeader(title = stringResource(R.string.section_guards))
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (guards.callScreeningSupported) {
                        GuardStatusCard(
                            icon = Icons.Outlined.PhoneDisabled,
                            title = stringResource(R.string.guard_screening_title),
                            description = stringResource(R.string.guard_screening_desc),
                            isEnabled = guards.callScreeningHeld,
                            isOptional = false,
                            onClick = onRequestCallScreening,
                            testTag = "guard_screening_card"
                        )
                    }
                    GuardStatusCard(
                        icon = Icons.Outlined.NotificationsOff,
                        title = stringResource(R.string.guard_notification_title),
                        description = stringResource(R.string.guard_notification_desc),
                        isEnabled = guards.notificationListenerEnabled,
                        isOptional = false,
                        onClick = onOpenNotificationListener,
                        testTag = "guard_notification_card"
                    )
                    GuardStatusCard(
                        icon = Icons.Outlined.BatteryChargingFull,
                        title = stringResource(R.string.guard_battery_title),
                        description = stringResource(R.string.guard_battery_desc),
                        isEnabled = guards.ignoringBatteryOptimizations,
                        isOptional = true,
                        onClick = onOpenBatterySettings,
                        testTag = "guard_battery_card"
                    )
                }
            }

            item {
                UpiSafeCard(onOpenAppInfo = onOpenAppInfo)
            }

            item {
                SectionHeader(title = stringResource(R.string.section_quick_tools))
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onRunSelfTest,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("run_self_test_btn"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.primary
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Science,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.action_run_test),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenAddNumber,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_add_number_btn"),
                        border = BorderStroke(1.dp, extras.cardBorder),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Block,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.action_add_number),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionHeader(title = stringResource(R.string.section_recent_activity))
                    if (uiState.recentAlerts.isNotEmpty()) {
                        TextButton(
                            onClick = onNavigateToLogs,
                            modifier = Modifier.testTag("view_all_logs_btn")
                        ) {
                            Text(stringResource(R.string.action_view_all))
                        }
                    }
                }
            }

            if (uiState.recentAlerts.isEmpty()) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = MaterialTheme.shapes.large,
                        border = BorderStroke(1.dp, extras.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        QuietEmptyState(
                            title = stringResource(R.string.logs_empty_title),
                            subtitle = stringResource(R.string.logs_empty_subtitle),
                            showIllustration = true,
                            actionLabel = stringResource(R.string.action_run_test),
                            onAction = onRunSelfTest
                        )
                    }
                }
            } else {
                items(uiState.recentAlerts, key = { it.id }) { alert ->
                    AlertLogCard(
                        alert = alert,
                        isBlocked = blockedSet.contains(alert.phoneNumber),
                        isTrusted = trustedSet.contains(alert.phoneNumber),
                        showQuickActions = false,
                        onClick = { onAlertClick(alert) },
                        onToggleBlock = { onToggleBlock(alert, blockedSet.contains(alert.phoneNumber)) },
                        onToggleTrust = { onToggleTrust(alert, trustedSet.contains(alert.phoneNumber)) }
                    )
                }
            }
        }
    }
}

@Composable
private fun BrandTopRow(
    isFullyArmed: Boolean,
    masterOn: Boolean,
    coreArmedCount: Int,
    coreTotal: Int
) {
    val extras = LocalHushCallExtras.current
    val pillColor = when {
        isFullyArmed -> extras.successContainer
        !masterOn -> MaterialTheme.colorScheme.surfaceContainerHigh
        else -> extras.warningContainer
    }
    val pillTextColor = when {
        isFullyArmed -> extras.success
        !masterOn -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> extras.warning
    }
    val pillLabel = when {
        isFullyArmed -> "ARMED"
        !masterOn -> "PAUSED"
        else -> "$coreArmedCount/$coreTotal ON"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = stringResource(R.string.brand_tagline),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Surface(
            color = pillColor,
            shape = RoundedCornerShape(999.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(pillTextColor)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = pillLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = pillTextColor
                )
            }
        }
    }
}

@Composable
private fun HeroShieldCard(
    masterOn: Boolean,
    coreArmedCount: Int,
    coreTotal: Int,
    isFullyArmed: Boolean,
    onToggleMasterShield: (Boolean) -> Unit
) {
    val extras = LocalHushCallExtras.current
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_shield_hero_1798540561905)
    } else null

    val infiniteTransition = rememberInfiniteTransition(label = "shield_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.22f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_scale"
    )
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_alpha"
    )

    val statusTint by animateColorAsState(
        targetValue = when {
            isFullyArmed -> extras.success
            !masterOn -> Color(0xFF9FB2AC)
            else -> extras.warning
        },
        label = "status_tint"
    )

    val titleRes = when {
        !masterOn -> R.string.status_paused_title
        coreArmedCount == coreTotal -> R.string.status_active_title
        coreArmedCount > 0 -> R.string.status_partial_title
        else -> R.string.status_setup_title
    }
    val subtitleRes = when {
        !masterOn -> R.string.status_paused_subtitle
        coreArmedCount == coreTotal -> R.string.status_active_subtitle
        coreArmedCount > 0 -> R.string.status_partial_subtitle
        else -> R.string.status_setup_subtitle
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        border = BorderStroke(1.dp, statusTint.copy(alpha = 0.35f)),
        color = Color(0xFF0D1F1A)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp)
        ) {
            AsyncImage(
                model = R.drawable.img_shield_hero_1798540561905,
                contentDescription = stringResource(titleRes),
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(if (masterOn) 0.92f else 0.35f)
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0x660A1412),
                                Color(0xD90A1412)
                            )
                        )
                    )
            )
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(58.dp)) {
                        if (isFullyArmed) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .scale(pulseScale)
                                    .clip(CircleShape)
                                    .background(statusTint.copy(alpha = pulseAlpha))
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(statusTint.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isFullyArmed) Icons.Rounded.Shield else Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = statusTint,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            text = stringResource(titleRes),
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color(0xFFECF7F2)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(subtitleRes),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFB5CEC5),
                            maxLines = 2
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Switch(
                    checked = masterOn,
                    onCheckedChange = onToggleMasterShield,
                    modifier = Modifier.testTag("master_shield_switch")
                )
            }
        }
    }
}

@Composable
private fun MetricsStrip(
    todayCount: Int,
    preRingCount: Int,
    silencedCount: Int,
    blockedCount: Int
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        MetricTile(stringResource(R.string.metric_today), todayCount, Modifier.weight(1f))
        MetricTile(stringResource(R.string.metric_pre_ring), preRingCount, Modifier.weight(1f))
        MetricTile(stringResource(R.string.metric_silenced), silencedCount, Modifier.weight(1f))
        MetricTile(stringResource(R.string.metric_blocked), blockedCount, Modifier.weight(1f))
    }
}

@Composable
private fun MetricTile(label: String, value: Int, modifier: Modifier = Modifier) {
    val extras = LocalHushCallExtras.current
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, extras.cardBorder)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value.toString(),
                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = JetBrainsMono),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun GuardStatusCard(
    icon: ImageVector,
    title: String,
    description: String,
    isEnabled: Boolean,
    isOptional: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val extras = LocalHushCallExtras.current
    val badgeBg = when {
        isEnabled -> extras.successContainer
        isOptional -> MaterialTheme.colorScheme.surfaceContainerHigh
        else -> extras.warningContainer
    }
    val badgeFg = when {
        isEnabled -> extras.success
        isOptional -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> extras.warning
    }
    val badgeLabel = when {
        isEnabled -> stringResource(R.string.action_enabled)
        isOptional -> "Optional"
        else -> stringResource(R.string.action_enable)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag(testTag),
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, if (isEnabled) extras.success.copy(alpha = 0.35f) else extras.cardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isEnabled) extras.successContainer else MaterialTheme.colorScheme.surfaceContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isEnabled) Icons.Rounded.CheckCircle else icon,
                    contentDescription = null,
                    tint = if (isEnabled) extras.success else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Surface(color = badgeBg, shape = RoundedCornerShape(999.dp)) {
                Text(
                    text = badgeLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = badgeFg,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun UpiSafeCard(onOpenAppInfo: () -> Unit) {
    val extras = LocalHushCallExtras.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("upi_safe_card"),
        color = extras.successContainer,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, extras.success.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Outlined.VerifiedUser,
                    contentDescription = null,
                    tint = extras.success,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.upi_safe_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = extras.success,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    color = extras.success.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = stringResource(R.string.upi_safe_badge),
                        style = MaterialTheme.typography.labelSmall,
                        color = extras.success,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.upi_safe_body),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            TextButton(
                onClick = onOpenAppInfo,
                modifier = Modifier.testTag("upi_open_app_info_btn")
            ) {
                Text(
                    text = stringResource(R.string.upi_safe_open_app_info),
                    color = extras.success
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onBackground
    )
}
