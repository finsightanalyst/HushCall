package com.example.service

import android.accessibilityservice.AccessibilityService
import android.os.Build
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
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
import java.util.Locale

class SpamOverlayAccessibilityService : AccessibilityService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var cachedRules: List<FilterRuleEntity> = emptyList()

    @Volatile
    private var cachedNumbers: List<BlockedNumberEntity> = emptyList()

    @Volatile
    private var cachedSettings: ShieldSettings = ShieldSettings()

    override fun onServiceConnected() {
        super.onServiceConnected()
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

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val settings = cachedSettings
        if (!settings.masterShieldEnabled) return

        val pkg = event.packageName?.toString().orEmpty()
        if (pkg.isEmpty() || pkg == packageName) return

        // Avoid inspecting pure launcher or keyboard events unless explicitly a spam toast/notification
        val isTelecomOrCarrier = SpamAlertMatcher.isKnownTelecomPackage(pkg)
        if (!isTelecomOrCarrier &&
            (pkg.contains("launcher") || pkg.contains("inputmethod") || pkg.contains("keyboard") || pkg == "com.android.systemui")
        ) {
            if (event.eventType != AccessibilityEvent.TYPE_NOTIFICATION_STATE_CHANGED) return
        }

        val collectedText = buildString {
            event.text?.forEach { cs ->
                if (!cs.isNullOrBlank()) {
                    append(cs).append(' ')
                }
            }
            if (!event.contentDescription.isNullOrBlank()) {
                append(event.contentDescription).append(' ')
            }
        }

        val rootNode = if (event.eventType != AccessibilityEvent.TYPE_NOTIFICATION_STATE_CHANGED) {
            runCatching { rootInActiveWindow }.getOrNull()
        } else null

        val windowText = if (rootNode != null) {
            val sb = StringBuilder()
            collectNodeText(rootNode, sb, depth = 0, counter = intArrayOf(0))
            sb.toString()
        } else {
            ""
        }

        val combinedText = "$collectedText $windowText".trim()
        if (combinedText.isBlank()) {
            recycleSafely(rootNode)
            return
        }

        val match = SpamAlertMatcher.evaluate(
            text = combinedText,
            packageName = pkg,
            rules = cachedRules,
            managedNumbers = cachedNumbers
        )

        if (match == null) {
            recycleSafely(rootNode)
            return
        }

        val snippet = combinedText.replace(Regex("\\s+"), " ").take(220)
        val signature = "OVR|$pkg|${match.phoneNumber}|${match.matchedRule}"

        var actionTaken = AlertAction.LOGGED_ONLY
        if (match.isTrusted && settings.respectAllowlist) {
            actionTaken = AlertAction.TRUSTED_SKIPPED
        } else if (settings.dismissOverlaysEnabled) {
            val clickedDismiss = rootNode?.let { tryClickDismissButton(it) } == true
            if (clickedDismiss) {
                actionTaken = AlertAction.DISMISSED
            } else if (
                settings.autoBackFallbackEnabled &&
                isTelecomOrCarrier &&
                event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
            ) {
                val backed = performGlobalAction(GLOBAL_ACTION_BACK)
                actionTaken = if (backed) AlertAction.DISMISSED else AlertAction.LOGGED_ONLY
            }
        }

        recycleSafely(rootNode)

        if (!SpamAlertMatcher.shouldRecord(signature)) return

        if (actionTaken == AlertAction.DISMISSED && settings.hapticFeedbackOnIntercept) {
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
                    displayTitle = if (match.isExplicitlyBlocked) {
                        "Blocked Caller Overlay"
                    } else {
                        "${match.carrier} Spam Alert"
                    },
                    rawSnippet = snippet,
                    packageName = pkg,
                    carrier = match.carrier,
                    source = AlertSource.OVERLAY,
                    matchedRule = match.matchedRule,
                    actionTaken = actionTaken
                )
            )
        }
    }

    override fun onInterrupt() {
        // Nothing pending to release
    }

    override fun onDestroy() {
        _isConnected.value = false
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun collectNodeText(
        node: AccessibilityNodeInfo?,
        out: StringBuilder,
        depth: Int,
        counter: IntArray
    ) {
        if (node == null || depth > 8 || counter[0] > 70) return
        counter[0]++
        node.text?.let {
            if (it.isNotBlank()) out.append(it).append(' ')
        }
        node.contentDescription?.let {
            if (it.isNotBlank()) out.append(it).append(' ')
        }
        val childCount = node.childCount
        for (i in 0 until childCount) {
            val child = node.getChild(i) ?: continue
            collectNodeText(child, out, depth + 1, counter)
            recycleSafely(child)
        }
    }

    private fun tryClickDismissButton(root: AccessibilityNodeInfo): Boolean {
        val candidate = findDismissNode(root, depth = 0, counter = intArrayOf(0)) ?: return false
        val clicked = runCatching {
            if (candidate.isClickable) {
                candidate.performAction(AccessibilityNodeInfo.ACTION_CLICK)
            } else {
                var parent = candidate.parent
                var didClick = false
                var hops = 0
                while (parent != null && hops < 3) {
                    if (parent.isClickable) {
                        didClick = parent.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                        recycleSafely(parent)
                        break
                    }
                    val next = parent.parent
                    recycleSafely(parent)
                    parent = next
                    hops++
                }
                didClick
            }
        }.getOrDefault(false)
        recycleSafely(candidate)
        return clicked
    }

    private fun findDismissNode(
        node: AccessibilityNodeInfo?,
        depth: Int,
        counter: IntArray
    ): AccessibilityNodeInfo? {
        if (node == null || depth > 8 || counter[0] > 90) return null
        counter[0]++
        val label = "${node.text ?: ""} ${node.contentDescription ?: ""}"
            .trim()
            .lowercase(Locale.ROOT)
        val viewId = node.viewIdResourceName?.lowercase(Locale.ROOT).orEmpty()

        val matchesLabel = label.isNotEmpty() && label.length <= 24 &&
            SpamAlertMatcher.DISMISS_BUTTON_KEYWORDS.any { kw ->
                label == kw || label.contains(kw)
            }
        val matchesId = viewId.contains("dismiss") ||
            viewId.contains("close") ||
            viewId.contains("btn_ignore") ||
            viewId.contains("iv_close")

        if ((matchesLabel || matchesId) && (node.isClickable || node.parent?.isClickable == true)) {
            return AccessibilityNodeInfo.obtain(node)
        }

        val childCount = node.childCount
        for (i in 0 until childCount) {
            val child = node.getChild(i) ?: continue
            val found = findDismissNode(child, depth + 1, counter)
            recycleSafely(child)
            if (found != null) return found
        }
        return null
    }

    private fun recycleSafely(node: AccessibilityNodeInfo?) {
        if (node != null && Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            @Suppress("DEPRECATION")
            runCatching { node.recycle() }
        }
    }

    companion object {
        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()
    }
}
