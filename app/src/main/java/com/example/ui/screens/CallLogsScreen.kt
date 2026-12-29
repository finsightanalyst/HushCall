package com.example.ui.screens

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.InterceptedAlertEntity
import com.example.ui.HushCallUiState
import com.example.ui.LogFilter
import com.example.ui.components.AlertLogCard
import com.example.ui.components.QuietEmptyState
import com.example.ui.theme.LocalHushCallExtras

@Composable
fun CallLogsScreen(
    uiState: HushCallUiState,
    onSearchChange: (String) -> Unit,
    onFilterChange: (LogFilter) -> Unit,
    onAlertClick: (InterceptedAlertEntity) -> Unit,
    onToggleBlock: (InterceptedAlertEntity, Boolean) -> Unit,
    onToggleTrust: (InterceptedAlertEntity, Boolean) -> Unit,
    onClearAll: () -> Unit,
    onRunSelfTest: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extras = LocalHushCallExtras.current
    var showClearConfirm by remember { mutableStateOf(false) }

    val blockedSet = uiState.blockedNumbers.map { it.phoneNumber }.toSet()
    val trustedSet = uiState.trustedNumbers.map { it.phoneNumber }.toSet()

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text(stringResource(R.string.logs_clear_title)) },
            text = { Text(stringResource(R.string.logs_clear_body)) },
            confirmButton = {
                Button(
                    onClick = {
                        onClearAll()
                        showClearConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = extras.danger),
                    modifier = Modifier.testTag("confirm_clear_logs_btn")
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.logs_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${uiState.filteredAlerts.size} of ${uiState.allAlerts.size} intercepted locally",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (uiState.allAlerts.isNotEmpty()) {
                    IconButton(
                        onClick = { showClearConfirm = true },
                        modifier = Modifier.testTag("clear_logs_icon_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteSweep,
                            contentDescription = stringResource(R.string.action_clear),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            OutlinedTextField(
                value = uiState.logSearchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text(stringResource(R.string.logs_search_hint)) },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (uiState.logSearchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("logs_search_input")
            )

            Spacer(modifier = Modifier.height(8.dp))

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(LogFilter.entries) { filter ->
                    FilterChip(
                        selected = uiState.activeLogFilter == filter,
                        onClick = { onFilterChange(filter) },
                        label = { Text(filter.label) },
                        modifier = Modifier.testTag("log_filter_chip_${filter.name.lowercase()}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (uiState.filteredAlerts.isEmpty()) {
                QuietEmptyState(
                    title = if (uiState.allAlerts.isEmpty()) {
                        stringResource(R.string.logs_empty_title)
                    } else {
                        "No Matching Logs"
                    },
                    subtitle = if (uiState.allAlerts.isEmpty()) {
                        stringResource(R.string.logs_empty_subtitle)
                    } else {
                        "Try adjusting your search query or switching filter chips."
                    },
                    showIllustration = uiState.allAlerts.isEmpty(),
                    actionLabel = if (uiState.allAlerts.isEmpty()) stringResource(R.string.action_run_test) else null,
                    onAction = if (uiState.allAlerts.isEmpty()) onRunSelfTest else null
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(uiState.filteredAlerts, key = { it.id }) { alert ->
                        val isBlocked = blockedSet.contains(alert.phoneNumber)
                        val isTrusted = trustedSet.contains(alert.phoneNumber)
                        AlertLogCard(
                            alert = alert,
                            isBlocked = isBlocked,
                            isTrusted = isTrusted,
                            showQuickActions = true,
                            onClick = { onAlertClick(alert) },
                            onToggleBlock = { onToggleBlock(alert, isBlocked) },
                            onToggleTrust = { onToggleTrust(alert, isTrusted) }
                        )
                    }
                }
            }
        }
    }
}
