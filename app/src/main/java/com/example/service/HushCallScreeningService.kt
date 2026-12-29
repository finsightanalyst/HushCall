package com.example.service

import android.os.Build
import android.telecom.Call
import android.telecom.CallScreeningService
import com.example.HushCallApp
import com.example.data.HushCallRepository
import com.example.data.local.AlertAction
import com.example.data.local.AlertSource
import com.example.data.local.InterceptedAlertEntity
import com.example.data.local.NumberListType
import com.example.domain.SpamAlertMatcher
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull

class HushCallScreeningService : CallScreeningService() {

    override fun onScreenCall(callDetails: Call.Details) {
        val rawNumber = callDetails.handle?.schemeSpecificPart.orEmpty()
        val normalized = HushCallRepository.normalizePhone(rawNumber)
        val digits = normalized.filter { it.isDigit() }.removePrefix("91")

        val app = application as? HushCallApp
        if (app == null || normalized.isEmpty()) {
            respondAllow(callDetails)
            return
        }

        val settings = app.container.preferences.settings.value
        if (!settings.masterShieldEnabled) {
            respondAllow(callDetails)
            return
        }

        val repo = app.container.repository
        val managedNumbers = runBlocking {
            withTimeoutOrNull(800L) { repo.getManagedNumbersOnce() }
        }.orEmpty()

        val trusted = managedNumbers.firstOrNull {
            it.listType == NumberListType.TRUSTED && SpamAlertMatcher.numberMatches(normalized, it.phoneNumber)
        }
        if (trusted != null && settings.respectAllowlist) {
            respondAllow(callDetails)
            return
        }

        val blockedEntry = managedNumbers.firstOrNull {
            it.listType == NumberListType.BLOCKED && it.blockPreRing &&
                SpamAlertMatcher.numberMatches(normalized, it.phoneNumber)
        }

        val prefixReason = when {
            blockedEntry != null -> "Blocklist: ${blockedEntry.phoneNumber}"
            settings.preRingBlock140Enabled && digits.startsWith("140") -> "India 140 Telemarketer Series"
            settings.preRingBlock160Enabled && digits.startsWith("160") -> "India 160 Promotional Series"
            else -> null
        }

        if (prefixReason == null) {
            respondAllow(callDetails)
            return
        }

        val responseBuilder = CallResponse.Builder()
            .setDisallowCall(true)
            .setRejectCall(true)
            .setSkipNotification(true)
            .setSkipCallLog(false)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            responseBuilder.setSilenceCall(true)
        }

        respondToCall(callDetails, responseBuilder.build())

        if (settings.hapticFeedbackOnIntercept) {
            ServiceStatusHelper.performSubtleHaptic(this)
        }

        app.container.applicationScope.launch {
            if (blockedEntry != null) {
                repo.incrementHitCount(blockedEntry.phoneNumber)
            }
            repo.logAlert(
                InterceptedAlertEntity(
                    phoneNumber = normalized,
                    displayTitle = "Pre-Ring Blocked Call",
                    rawSnippet = "Silently rejected before ringing ($prefixReason)",
                    packageName = "android.telecom",
                    carrier = if (digits.startsWith("140") || digits.startsWith("160")) "TRAI Series" else "Blocklist",
                    source = AlertSource.PRE_RING,
                    matchedRule = prefixReason,
                    actionTaken = AlertAction.REJECTED
                )
            )
        }
    }

    private fun respondAllow(callDetails: Call.Details) {
        respondToCall(callDetails, CallResponse.Builder().build())
    }
}
