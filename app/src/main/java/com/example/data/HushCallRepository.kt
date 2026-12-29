package com.example.data

import com.example.data.local.BlockedNumberDao
import com.example.data.local.BlockedNumberEntity
import com.example.data.local.FilterRuleDao
import com.example.data.local.FilterRuleEntity
import com.example.data.local.HushCallDatabase
import com.example.data.local.InterceptedAlertDao
import com.example.data.local.InterceptedAlertEntity
import com.example.data.local.NumberListType
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class HushCallRepository(
    private val alertDao: InterceptedAlertDao,
    private val blockedNumberDao: BlockedNumberDao,
    private val filterRuleDao: FilterRuleDao
) {
    val alerts: Flow<List<InterceptedAlertEntity>> = alertDao.observeAll()
    val recentAlerts: Flow<List<InterceptedAlertEntity>> = alertDao.observeRecent(limit = 4)
    val managedNumbers: Flow<List<BlockedNumberEntity>> = blockedNumberDao.observeAll()
    val filterRules: Flow<List<FilterRuleEntity>> = filterRuleDao.observeAll()

    suspend fun ensureDefaultRulesSeeded() {
        if (filterRuleDao.count() == 0) {
            filterRuleDao.insertAll(HushCallDatabase.DEFAULT_FILTER_RULES)
        }
    }

    suspend fun logAlert(alert: InterceptedAlertEntity): Long = alertDao.insert(alert)

    suspend fun deleteAlert(id: Long) = alertDao.deleteById(id)

    suspend fun clearAllAlerts() = alertDao.clearAll()

    suspend fun getEnabledRulesOnce(): List<FilterRuleEntity> = filterRuleDao.getEnabledOnce()

    suspend fun getManagedNumbersOnce(): List<BlockedNumberEntity> = blockedNumberDao.getAllOnce()

    suspend fun setNumberListType(
        phoneNumber: String,
        label: String = "",
        carrier: String = "",
        listType: NumberListType,
        blockPreRing: Boolean = listType == NumberListType.BLOCKED
    ) {
        val normalized = normalizePhone(phoneNumber)
        if (normalized.isBlank()) return
        blockedNumberDao.upsert(
            BlockedNumberEntity(
                phoneNumber = normalized,
                label = label.trim(),
                carrier = carrier.trim(),
                listType = listType,
                blockPreRing = blockPreRing,
                addedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun removeManagedNumber(phoneNumber: String) =
        blockedNumberDao.deleteByNumber(phoneNumber)

    suspend fun incrementHitCount(phoneNumber: String) =
        blockedNumberDao.incrementHitCount(phoneNumber)

    suspend fun addRule(keyword: String, category: String, carrierScope: String) {
        val clean = keyword.trim()
        if (clean.isEmpty()) return
        filterRuleDao.insert(
            FilterRuleEntity(
                keyword = clean,
                category = category.ifBlank { "Custom" },
                carrierScope = carrierScope.ifBlank { "All" },
                isEnabled = true,
                isBuiltIn = false
            )
        )
    }

    suspend fun setRuleEnabled(id: Long, enabled: Boolean) = filterRuleDao.setEnabled(id, enabled)

    suspend fun deleteRule(id: Long) = filterRuleDao.deleteById(id)

    suspend fun exportAlertsCsv(): String {
        val all = alertDao.getAllOnce()
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
        val sb = StringBuilder()
        sb.appendLine("Timestamp,PhoneNumber,Carrier,Source,Action,MatchedRule,Package,Snippet")
        for (item in all) {
            sb.append(csvEscape(sdf.format(Date(item.timestamp)))).append(',')
                .append(csvEscape(item.phoneNumber)).append(',')
                .append(csvEscape(item.carrier)).append(',')
                .append(csvEscape(item.source.label)).append(',')
                .append(csvEscape(item.actionTaken.label)).append(',')
                .append(csvEscape(item.matchedRule)).append(',')
                .append(csvEscape(item.packageName)).append(',')
                .append(csvEscape(item.rawSnippet))
                .appendLine()
        }
        return sb.toString()
    }

    private fun csvEscape(value: String): String {
        val sanitized = value.replace("\n", " ").replace("\r", " ").replace("\"", "\"\"")
        return "\"$sanitized\""
    }

    companion object {
        fun normalizePhone(raw: String): String {
            val trimmed = raw.trim()
            val digitsOnly = trimmed.filter { it.isDigit() }
            if (digitsOnly.isEmpty()) return ""
            return when {
                trimmed.startsWith("+91") && digitsOnly.length == 12 -> "+$digitsOnly"
                digitsOnly.startsWith("91") && digitsOnly.length == 12 -> "+$digitsOnly"
                digitsOnly.length == 10 && (digitsOnly.startsWith("6") ||
                    digitsOnly.startsWith("7") ||
                    digitsOnly.startsWith("8") ||
                    digitsOnly.startsWith("9")) -> "+91$digitsOnly"
                trimmed.startsWith("+") -> "+$digitsOnly"
                else -> digitsOnly
            }
        }
    }
}
