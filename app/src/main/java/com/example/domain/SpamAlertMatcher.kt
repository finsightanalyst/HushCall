package com.example.domain

import com.example.data.HushCallRepository
import com.example.data.local.BlockedNumberEntity
import com.example.data.local.FilterRuleEntity
import com.example.data.local.NumberListType
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

data class MatchResult(
    val matchedRule: String,
    val phoneNumber: String,
    val carrier: String,
    val isTrusted: Boolean,
    val isExplicitlyBlocked: Boolean
)

/**
 * Pure Kotlin matcher for Indian carrier spam warning overlays, notifications, and calls.
 */
object SpamAlertMatcher {
    private const val DEDUP_WINDOW_MS = 8_000L
    private val recentSignatures = ConcurrentHashMap<String, Long>()

    // Matches Indian +91 numbers, 140/160 telemarketer series, or 10-digit numbers
    private val PHONE_REGEX = Regex(
        """(?:\+91[\s\-]?|0)?(?:140\d{7}|160\d{7}|[6-9]\d{4}[\s\-]?\d{5}|[6-9]\d{9}|\d{10,12})"""
    )

    // Safe button labels typically present on dismissible spam popups/alerts
    val DISMISS_BUTTON_KEYWORDS = listOf(
        "dismiss", "close", "ignore", "not now", "got it", "ok", "okay", "cancel", "hide", "skip"
    )

    // Strictly scoped dialer, telecom, and Indian carrier packages for Accessibility overlay guarding.
    // Never includes payment, UPI, banking, messaging, or general apps.
    val KNOWN_TELECOM_PACKAGES = setOf(
        "com.google.android.dialer",
        "com.android.dialer",
        "com.android.incallui",
        "com.android.phone",
        "com.android.server.telecom",
        "com.samsung.android.incallui",
        "com.samsung.android.dialer",
        "com.oplus.dialer",
        "com.coloros.dialer",
        "com.oneplus.dialer",
        "com.vivo.dialer",
        "com.miui.dialer",
        "com.myairtelapp",
        "com.jio.myjio",
        "com.jio.jioengage",
        "com.mventus.selfcare.activity", // Vi app
        "in.bsnl.selfcare"
    )

    fun isAllowedAccessibilityPackage(packageName: String): Boolean {
        return KNOWN_TELECOM_PACKAGES.contains(packageName.lowercase(Locale.ROOT))
    }

    fun evaluate(
        text: String,
        packageName: String,
        rules: List<FilterRuleEntity>,
        managedNumbers: List<BlockedNumberEntity>,
        isSelfTest: Boolean = false
    ): MatchResult? {
        if (text.isBlank()) return null
        val lowerText = text.lowercase(Locale.ROOT)
        val extractedPhone = extractPhoneNumber(text)
        val normalizedPhone = if (extractedPhone.isNotEmpty()) {
            HushCallRepository.normalizePhone(extractedPhone)
        } else {
            ""
        }
        val carrier = detectCarrier(lowerText, packageName)

        val trustedMatch = if (normalizedPhone.isNotEmpty()) {
            managedNumbers.firstOrNull {
                it.listType == NumberListType.TRUSTED && numberMatches(normalizedPhone, it.phoneNumber)
            }
        } else null

        val blockedMatch = if (normalizedPhone.isNotEmpty()) {
            managedNumbers.firstOrNull {
                it.listType == NumberListType.BLOCKED && numberMatches(normalizedPhone, it.phoneNumber)
            }
        } else null

        if (trustedMatch != null && !isSelfTest) {
            return MatchResult(
                matchedRule = "Trusted: ${trustedMatch.phoneNumber}",
                phoneNumber = normalizedPhone,
                carrier = carrier,
                isTrusted = true,
                isExplicitlyBlocked = false
            )
        }

        if (blockedMatch != null) {
            return MatchResult(
                matchedRule = "Blocklist: ${blockedMatch.phoneNumber}",
                phoneNumber = normalizedPhone,
                carrier = carrier,
                isTrusted = false,
                isExplicitlyBlocked = true
            )
        }

        val matchingRule = rules.firstOrNull { rule ->
            rule.isEnabled && rule.keyword.isNotBlank() &&
                lowerText.contains(rule.keyword.lowercase(Locale.ROOT))
        }

        if (matchingRule != null) {
            return MatchResult(
                matchedRule = matchingRule.keyword,
                phoneNumber = normalizedPhone.ifEmpty { "Unknown" },
                carrier = carrier,
                isTrusted = false,
                isExplicitlyBlocked = false
            )
        }

        // Extra safeguard for known carrier/telecom packages mentioning spam + warning/alert
        if (isKnownTelecomPackage(packageName) &&
            lowerText.contains("spam") &&
            (lowerText.contains("alert") || lowerText.contains("warning") || lowerText.contains("block") || lowerText.contains("call"))
        ) {
            return MatchResult(
                matchedRule = "Carrier Spam Heuristic",
                phoneNumber = normalizedPhone.ifEmpty { "Unknown" },
                carrier = carrier,
                isTrusted = false,
                isExplicitlyBlocked = false
            )
        }

        return null
    }

    fun isKnownTelecomPackage(packageName: String): Boolean {
        val lower = packageName.lowercase(Locale.ROOT)
        return KNOWN_TELECOM_PACKAGES.contains(lower) ||
            lower.contains("dialer") ||
            lower.contains("incallui") ||
            lower.contains("telecom") ||
            lower.contains("airtel") ||
            lower.contains("jio") ||
            lower.contains("bsnl") ||
            lower.contains("vodafone") ||
            lower.contains("myvi")
    }

    fun extractPhoneNumber(text: String): String {
        val match = PHONE_REGEX.find(text)?.value ?: return ""
        return match.replace(" ", "").replace("-", "")
    }

    fun detectCarrier(lowerText: String, packageName: String): String {
        val lowerPkg = packageName.lowercase(Locale.ROOT)
        return when {
            lowerText.contains("airtel") || lowerPkg.contains("airtel") -> "Airtel"
            lowerText.contains("jio") || lowerPkg.contains("jio") -> "Jio"
            lowerText.contains("bsnl") || lowerPkg.contains("bsnl") -> "BSNL"
            lowerText.contains("vi spam") || lowerText.contains("vi alert") ||
                lowerText.contains("vodafone") || lowerPkg.contains("mventus") -> "Vi"
            lowerPkg.contains("truecaller") -> "Truecaller"
            lowerPkg.contains("dialer") || lowerPkg.contains("incallui") || lowerPkg.contains("phone") -> "Dialer"
            lowerPkg.contains("hushcall") || lowerPkg.contains("com.example") -> "Self-Test"
            else -> "Carrier Alert"
        }
    }

    fun numberMatches(incomingNormalized: String, ruleRaw: String): Boolean {
        val incomingDigits = incomingNormalized.filter { it.isDigit() }
        val ruleDigits = ruleRaw.filter { it.isDigit() }
        if (incomingDigits.isEmpty() || ruleDigits.isEmpty()) return false
        return if (ruleDigits.length <= 6) {
            // Prefix match (e.g., 140, 160, 1409)
            incomingDigits.startsWith(ruleDigits) ||
                incomingDigits.removePrefix("91").startsWith(ruleDigits)
        } else {
            incomingDigits.endsWith(ruleDigits.takeLast(10)) || ruleDigits.endsWith(incomingDigits.takeLast(10))
        }
    }

    /**
     * Prevents repeated window redraws from creating duplicate log rows.
     */
    fun shouldRecord(signature: String, nowMs: Long = System.currentTimeMillis()): Boolean {
        // Prune stale signatures occasionally
        if (recentSignatures.size > 64) {
            recentSignatures.entries.removeIf { nowMs - it.value > DEDUP_WINDOW_MS * 3 }
        }
        val previous = recentSignatures[signature]
        if (previous != null && nowMs - previous < DEDUP_WINDOW_MS) {
            return false
        }
        recentSignatures[signature] = nowMs
        return true
    }

    fun clearDedupCache() {
        recentSignatures.clear()
    }
}
