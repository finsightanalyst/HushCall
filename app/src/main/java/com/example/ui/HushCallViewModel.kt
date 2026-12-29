package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.data.ShieldSettings
import com.example.data.local.AlertAction
import com.example.data.local.AlertSource
import com.example.data.local.BlockedNumberEntity
import com.example.data.local.FilterRuleEntity
import com.example.data.local.InterceptedAlertEntity
import com.example.data.local.NumberListType
import com.example.data.local.ThemeMode
import com.example.service.ServiceStatusHelper
import com.example.service.SpamNotificationListenerService
import com.example.service.SpamOverlayAccessibilityService
import com.example.service.SystemGuardStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar

enum class LogFilter(val label: String) {
    ALL("All"),
    OVERLAYS("Overlays"),
    NOTIFICATIONS("Notifications"),
    PRE_RING("Pre-Ring"),
    BLOCKED("Blocked"),
    TRUSTED("Trusted")
}

data class ShieldMetrics(
    val caughtToday: Int = 0,
    val overlaysDismissed: Int = 0,
    val alertsSilenced: Int = 0,
    val blockedNumbersCount: Int = 0
)

data class HushCallUiState(
    val settings: ShieldSettings = ShieldSettings(),
    val guardStatus: SystemGuardStatus = SystemGuardStatus(),
    val accessibilityLiveConnected: Boolean = false,
    val notificationLiveConnected: Boolean = false,
    val allAlerts: List<InterceptedAlertEntity> = emptyList(),
    val filteredAlerts: List<InterceptedAlertEntity> = emptyList(),
    val recentAlerts: List<InterceptedAlertEntity> = emptyList(),
    val blockedNumbers: List<BlockedNumberEntity> = emptyList(),
    val trustedNumbers: List<BlockedNumberEntity> = emptyList(),
    val filterRules: List<FilterRuleEntity> = emptyList(),
    val metrics: ShieldMetrics = ShieldMetrics(),
    val logSearchQuery: String = "",
    val activeLogFilter: LogFilter = LogFilter.ALL
)

private data class FilterInputs(
    val query: String,
    val filter: LogFilter,
    val status: SystemGuardStatus,
    val accConnected: Boolean,
    val notifConnected: Boolean
)

class HushCallViewModel(
    application: Application,
    private val container: AppContainer
) : AndroidViewModel(application) {

    private val repository = container.repository
    private val prefs = container.preferences

    private val _searchQuery = MutableStateFlow("")
    private val _activeFilter = MutableStateFlow(LogFilter.ALL)
    private val _guardStatus = MutableStateFlow(ServiceStatusHelper.checkStatus(application))

    private val filterInputsFlow = combine(
        _searchQuery,
        _activeFilter,
        _guardStatus,
        SpamOverlayAccessibilityService.isConnected,
        SpamNotificationListenerService.isConnected
    ) { query, filter, status, accConnected, notifConnected ->
        FilterInputs(query, filter, status, accConnected, notifConnected)
    }

    val uiState: StateFlow<HushCallUiState> = combine(
        prefs.settings,
        repository.alerts,
        repository.managedNumbers,
        repository.filterRules,
        filterInputsFlow
    ) { settings, alerts, managedNumbers, rules, inputs ->
        val blockedSet = managedNumbers
            .filter { it.listType == NumberListType.BLOCKED }
            .map { it.phoneNumber }
            .toSet()
        val trustedSet = managedNumbers
            .filter { it.listType == NumberListType.TRUSTED }
            .map { it.phoneNumber }
            .toSet()

        val filtered = alerts.filter { alert ->
            val matchesFilter = when (inputs.filter) {
                LogFilter.ALL -> true
                LogFilter.OVERLAYS -> alert.source == AlertSource.OVERLAY
                LogFilter.NOTIFICATIONS -> alert.source == AlertSource.NOTIFICATION
                LogFilter.PRE_RING -> alert.source == AlertSource.PRE_RING
                LogFilter.BLOCKED -> blockedSet.contains(alert.phoneNumber) ||
                    alert.actionTaken == AlertAction.REJECTED
                LogFilter.TRUSTED -> trustedSet.contains(alert.phoneNumber) ||
                    alert.actionTaken == AlertAction.TRUSTED_SKIPPED
            }
            val q = inputs.query.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                alert.phoneNumber.lowercase().contains(q) ||
                alert.carrier.lowercase().contains(q) ||
                alert.displayTitle.lowercase().contains(q) ||
                alert.rawSnippet.lowercase().contains(q) ||
                alert.matchedRule.lowercase().contains(q)
            matchesFilter && matchesQuery
        }

        val startOfDay = startOfTodayMillis()
        val metrics = ShieldMetrics(
            caughtToday = alerts.count { it.timestamp >= startOfDay },
            overlaysDismissed = alerts.count {
                it.source == AlertSource.OVERLAY && it.actionTaken == AlertAction.DISMISSED
            },
            alertsSilenced = alerts.count {
                it.source == AlertSource.NOTIFICATION && it.actionTaken == AlertAction.SILENCED
            },
            blockedNumbersCount = blockedSet.size
        )

        HushCallUiState(
            settings = settings,
            guardStatus = inputs.status,
            accessibilityLiveConnected = inputs.accConnected,
            notificationLiveConnected = inputs.notifConnected,
            allAlerts = alerts,
            filteredAlerts = filtered,
            recentAlerts = alerts.take(4),
            blockedNumbers = managedNumbers.filter { it.listType == NumberListType.BLOCKED },
            trustedNumbers = managedNumbers.filter { it.listType == NumberListType.TRUSTED },
            filterRules = rules,
            metrics = metrics,
            logSearchQuery = inputs.query,
            activeLogFilter = inputs.filter
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = HushCallUiState(guardStatus = ServiceStatusHelper.checkStatus(application))
    )

    fun refreshGuardStatus() {
        _guardStatus.value = ServiceStatusHelper.checkStatus(getApplication())
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setLogFilter(filter: LogFilter) {
        _activeFilter.value = filter
    }

    fun setMasterShieldEnabled(enabled: Boolean) {
        prefs.update { it.copy(masterShieldEnabled = enabled) }
    }

    fun setDismissOverlaysEnabled(enabled: Boolean) {
        prefs.update { it.copy(dismissOverlaysEnabled = enabled) }
    }

    fun setSilenceNotificationsEnabled(enabled: Boolean) {
        prefs.update { it.copy(silenceNotificationsEnabled = enabled) }
    }

    fun setAutoBackFallbackEnabled(enabled: Boolean) {
        prefs.update { it.copy(autoBackFallbackEnabled = enabled) }
    }

    fun setRespectAllowlist(enabled: Boolean) {
        prefs.update { it.copy(respectAllowlist = enabled) }
    }

    fun setHapticFeedback(enabled: Boolean) {
        prefs.update { it.copy(hapticFeedbackOnIntercept = enabled) }
    }

    fun setPreRingBlock140(enabled: Boolean) {
        prefs.update { it.copy(preRingBlock140Enabled = enabled) }
    }

    fun setPreRingBlock160(enabled: Boolean) {
        prefs.update { it.copy(preRingBlock160Enabled = enabled) }
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.update(explicitThemeChange = true) { it.copy(themeMode = mode) }
    }

    fun markDisclosureAccepted() {
        prefs.update { it.copy(accessibilityDisclosureAccepted = true) }
    }

    fun addOrUpdateNumber(
        phoneNumber: String,
        label: String,
        carrier: String,
        listType: NumberListType,
        blockPreRing: Boolean = listType == NumberListType.BLOCKED
    ) {
        viewModelScope.launch {
            repository.setNumberListType(phoneNumber, label, carrier, listType, blockPreRing)
        }
    }

    fun removeManagedNumber(phoneNumber: String) {
        viewModelScope.launch {
            repository.removeManagedNumber(phoneNumber)
        }
    }

    fun toggleAlertBlock(alert: InterceptedAlertEntity, currentlyBlocked: Boolean) {
        if (alert.phoneNumber.equals("Unknown", ignoreCase = true) || alert.phoneNumber.isBlank()) return
        viewModelScope.launch {
            if (currentlyBlocked) {
                repository.removeManagedNumber(alert.phoneNumber)
            } else {
                repository.setNumberListType(
                    phoneNumber = alert.phoneNumber,
                    label = alert.displayTitle,
                    carrier = alert.carrier,
                    listType = NumberListType.BLOCKED,
                    blockPreRing = true
                )
            }
        }
    }

    fun toggleAlertTrust(alert: InterceptedAlertEntity, currentlyTrusted: Boolean) {
        if (alert.phoneNumber.equals("Unknown", ignoreCase = true) || alert.phoneNumber.isBlank()) return
        viewModelScope.launch {
            if (currentlyTrusted) {
                repository.removeManagedNumber(alert.phoneNumber)
            } else {
                repository.setNumberListType(
                    phoneNumber = alert.phoneNumber,
                    label = alert.displayTitle,
                    carrier = alert.carrier,
                    listType = NumberListType.TRUSTED,
                    blockPreRing = false
                )
            }
        }
    }

    fun deleteAlert(id: Long) {
        viewModelScope.launch { repository.deleteAlert(id) }
    }

    fun clearAllAlerts() {
        viewModelScope.launch { repository.clearAllAlerts() }
    }

    fun addKeywordRule(keyword: String, category: String, carrierScope: String) {
        viewModelScope.launch { repository.addRule(keyword, category, carrierScope) }
    }

    fun setRuleEnabled(id: Long, enabled: Boolean) {
        viewModelScope.launch { repository.setRuleEnabled(id, enabled) }
    }

    fun deleteRule(id: Long) {
        viewModelScope.launch { repository.deleteRule(id) }
    }

    suspend fun buildCsvExport(): String = repository.exportAlertsCsv()

    private fun startOfTodayMillis(): Long {
        return Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    class Factory(
        private val application: Application,
        private val container: AppContainer
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HushCallViewModel(application, container) as T
        }
    }
}
