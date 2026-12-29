package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.BlockedNumberEntity
import com.example.data.local.FilterRuleEntity
import com.example.data.local.NumberListType
import com.example.ui.HushCallUiState
import com.example.ui.components.AddKeywordDialog
import com.example.ui.components.AddNumberDialog
import com.example.ui.components.CarrierBadge
import com.example.ui.components.QuietEmptyState
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalHushCallExtras

@Composable
fun BlocklistRulesScreen(
    uiState: HushCallUiState,
    onAddOrUpdateNumber: (phone: String, label: String, carrier: String, listType: NumberListType, blockPreRing: Boolean) -> Unit,
    onRemoveNumber: (String) -> Unit,
    onAddKeyword: (keyword: String, category: String, carrierScope: String) -> Unit,
    onToggleRule: (Long, Boolean) -> Unit,
    onDeleteRule: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var showAddNumberDialog by remember { mutableStateOf(false) }
    var showAddKeywordDialog by remember { mutableStateOf(false) }

    val tabs = listOf(
        stringResource(R.string.tab_blocklist) to uiState.blockedNumbers.size,
        stringResource(R.string.tab_trusted) to uiState.trustedNumbers.size,
        stringResource(R.string.tab_keywords) to uiState.filterRules.count { it.isEnabled }
    )

    if (showAddNumberDialog) {
        AddNumberDialog(
            initialListType = if (selectedTab == 1) NumberListType.TRUSTED else NumberListType.BLOCKED,
            onDismiss = { showAddNumberDialog = false },
            onSave = onAddOrUpdateNumber
        )
    }

    if (showAddKeywordDialog) {
        AddKeywordDialog(
            onDismiss = { showAddKeywordDialog = false },
            onSave = onAddKeyword
        )
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .align(Alignment.TopCenter)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Text(
                    text = stringResource(R.string.rules_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Manage blocked callers, trusted contacts & carrier alert keywords",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            SecondaryTabRow(selectedTabIndex = selectedTab) {
                tabs.forEachIndexed { index, (title, count) ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = {
                            Text(
                                text = "$title ($count)",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        modifier = Modifier.testTag("rules_tab_$index")
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            when (selectedTab) {
                0 -> NumberListPane(
                    entries = uiState.blockedNumbers,
                    listType = NumberListType.BLOCKED,
                    emptyTitle = stringResource(R.string.empty_blocklist_title),
                    emptySubtitle = stringResource(R.string.empty_blocklist_subtitle),
                    onTogglePreRing = { entry, enabled ->
                        onAddOrUpdateNumber(
                            entry.phoneNumber,
                            entry.label,
                            entry.carrier,
                            entry.listType,
                            enabled
                        )
                    },
                    onDelete = { onRemoveNumber(it.phoneNumber) }
                )

                1 -> NumberListPane(
                    entries = uiState.trustedNumbers,
                    listType = NumberListType.TRUSTED,
                    emptyTitle = stringResource(R.string.empty_trusted_title),
                    emptySubtitle = stringResource(R.string.empty_trusted_subtitle),
                    onTogglePreRing = { _, _ -> },
                    onDelete = { onRemoveNumber(it.phoneNumber) }
                )

                else -> KeywordRulesPane(
                    rules = uiState.filterRules,
                    onToggleRule = onToggleRule,
                    onDeleteRule = onDeleteRule
                )
            }
        }

        FloatingActionButton(
            onClick = {
                if (selectedTab == 2) showAddKeywordDialog = true else showAddNumberDialog = true
            },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("rules_add_fab")
        ) {
            Icon(
                imageVector = Icons.Outlined.Add,
                contentDescription = if (selectedTab == 2) "Add keyword" else "Add number"
            )
        }
    }
}

@Composable
private fun NumberListPane(
    entries: List<BlockedNumberEntity>,
    listType: NumberListType,
    emptyTitle: String,
    emptySubtitle: String,
    onTogglePreRing: (BlockedNumberEntity, Boolean) -> Unit,
    onDelete: (BlockedNumberEntity) -> Unit
) {
    val extras = LocalHushCallExtras.current
    if (entries.isEmpty()) {
        QuietEmptyState(
            title = emptyTitle,
            subtitle = emptySubtitle,
            showIllustration = false
        )
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(entries, key = { it.phoneNumber }) { entry ->
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, extras.cardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("managed_number_card_${entry.phoneNumber}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(
                                if (listType == NumberListType.BLOCKED) extras.dangerContainer else extras.infoContainer
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (listType == NumberListType.BLOCKED) {
                                Icons.Outlined.Block
                            } else {
                                Icons.Outlined.VerifiedUser
                            },
                            contentDescription = null,
                            tint = if (listType == NumberListType.BLOCKED) extras.danger else extras.info,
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
                                text = entry.phoneNumber,
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (entry.carrier.isNotBlank()) {
                                CarrierBadge(carrier = entry.carrier)
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        val subtitle = buildString {
                            if (entry.label.isNotBlank()) append(entry.label) else append(
                                if (listType == NumberListType.BLOCKED) "Auto-blocked" else "Trusted allowlist"
                            )
                            if (entry.hitCount > 0) append(" • ${entry.hitCount} hits")
                        }
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (listType == NumberListType.BLOCKED) {
                        Switch(
                            checked = entry.blockPreRing,
                            onCheckedChange = { onTogglePreRing(entry, it) },
                            modifier = Modifier.padding(end = 4.dp)
                        )
                    }
                    IconButton(
                        onClick = { onDelete(entry) },
                        modifier = Modifier.testTag("delete_number_${entry.phoneNumber}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = stringResource(R.string.action_delete),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KeywordRulesPane(
    rules: List<FilterRuleEntity>,
    onToggleRule: (Long, Boolean) -> Unit,
    onDeleteRule: (Long) -> Unit
) {
    val extras = LocalHushCallExtras.current
    if (rules.isEmpty()) {
        QuietEmptyState(
            title = stringResource(R.string.empty_keywords_title),
            subtitle = stringResource(R.string.empty_keywords_subtitle),
            showIllustration = false
        )
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(rules, key = { it.id }) { rule ->
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, extras.cardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("rule_card_${rule.id}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.TextFields,
                        contentDescription = null,
                        tint = if (rule.isEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "“${rule.keyword}”",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CarrierBadge(carrier = rule.carrierScope)
                            Text(
                                text = if (rule.isBuiltIn) rule.category else "${rule.category} • Custom",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (!rule.isBuiltIn) {
                        IconButton(
                            onClick = { onDeleteRule(rule.id) },
                            modifier = Modifier.testTag("delete_rule_${rule.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = stringResource(R.string.action_delete),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = rule.isEnabled,
                        onCheckedChange = { onToggleRule(rule.id, it) },
                        modifier = Modifier.testTag("toggle_rule_${rule.id}")
                    )
                }
            }
        }
    }
}
