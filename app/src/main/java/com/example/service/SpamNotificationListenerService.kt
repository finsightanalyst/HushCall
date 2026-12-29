package com.example.service

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.HushCallApp
import com.example.data.ShieldSettings
import com.example.data.local.AlertAction
import com.example.data.local.AlertSource
import com.example.data.local.BlockedNumberEntity
import com.example.data.local.FilterRuleEntity
import com.example.data.local.InterceptedAlertEntity
import com.example.domain.SpamAlertMatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class SpamNotificationListenerService : NotificationListenerService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var cachedRules: List<FilterRuleEntity> = emptyList()

    @Volatile
    private var cachedNumbers: List<BlockedNumberEntity> = emptyList()

    @Volatile
    private var cachedSettings: ShieldSettings = ShieldSettings()

    override fun onListenerConnected() {
        super.onListenerConnected()
        _isConnected.value = true
        val app = application as? HushCallApp ?: return
        val repo = app.container.repository
        val prefs = app.container.preferences

        serviceScope.launch {
            repo.ensureDefaultRulesSeeded()
            repo.filterRules.collect { cachedRules = it }
        }
        serviceScope.launch {
            repo.managedNumbers.collect { cachedNumbers = it }
        }
        serviceScope.launch {
            prefs.settings.collect { cachedSettings = it }
        }
    }

    override fun onListenerDisconnected() {
        _isConnected.value = false
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        val settings = cachedSettings
        if (!settings.masterShieldEnabled) return

        val notification = sbn.notification ?: return
        val extras = notification.extras ?: return
        val isSelfTest = extras.getBoolean(ServiceStatusHelper.EXTRA_IS_SELF_TEST, false)

        val pkg = sbn.packageName.orEmpty()
        if (pkg == packageName && !isSelfTest) return

        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString().orEmpty()
        val subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString().orEmpty()
        val ticker = notification.tickerText?.toString().orEmpty()

        val combinedText = listOf(title, bigText.ifBlank { text }, subText, ticker)
            .filter { it.isNotBlank() }
            .joinToString(" • ")

        if (combinedText.isBlank()) return

        val match = SpamAlertMatcher.evaluate(
            text = combinedText,
            packageName = pkg,
            rules = cachedRules,
            managedNumbers = cachedNumbers,
            isSelfTest = isSelfTest
        ) ?: return

        val signature = "NOTIF|$pkg|${match.phoneNumber}|${match.matchedRule}|$isSelfTest"
        if (!isSelfTest && !SpamAlertMatcher.shouldRecord(signature)) return

        val actionTaken = when {
            match.isTrusted && settings.respectAllowlist && !isSelfTest -> AlertAction.TRUSTED_SKIPPED
            settings.silenceNotificationsEnabled -> {
                runCatching { cancelNotification(sbn.key) }
                AlertAction.SILENCED
            }
            else -> AlertAction.LOGGED_ONLY
        }

        if (actionTaken == AlertAction.SILENCED && settings.hapticFeedbackOnIntercept) {
            ServiceStatusHelper.performSubtleHaptic(this)
        }

        val app = application as? HushCallApp ?: return
        val repo = app.container.repository
        serviceScope.launch {
            if (match.isExplicitlyBlocked) {
                repo.incrementHitCount(match.phoneNumber)
            }
            repo.logAlert(
                InterceptedAlertEntity(
                    phoneNumber = match.phoneNumber,
                    displayTitle = title.ifBlank { "${match.carrier} Spam Alert" }.take(80),
                    rawSnippet = combinedText.take(240),
                    packageName = pkg,
                    carrier = if (isSelfTest) "Self-Test" else match.carrier,
                    source = AlertSource.NOTIFICATION,
                    matchedRule = match.matchedRule,
                    actionTaken = actionTaken,
                    isSelfTest = isSelfTest
                )
            )
        }
    }

    override fun onDestroy() {
        _isConnected.value = false
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()
    }
}
