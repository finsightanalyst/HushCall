package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class AlertSource(val label: String) {
    OVERLAY("Overlay"),
    NOTIFICATION("Notification"),
    PRE_RING("Pre-Ring")
}

enum class AlertAction(val label: String) {
    DISMISSED("Dismissed"),
    SILENCED("Silenced"),
    REJECTED("Rejected"),
    LOGGED_ONLY("Logged"),
    TRUSTED_SKIPPED("Trusted")
}

enum class NumberListType {
    BLOCKED,
    TRUSTED
}

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    DARK("Dark"),
    LIGHT("Light")
}

@Entity(tableName = "intercepted_alerts")
data class InterceptedAlertEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val phoneNumber: String,
    val displayTitle: String,
    val rawSnippet: String,
    val packageName: String,
    val carrier: String,
    val source: AlertSource,
    val matchedRule: String,
    val actionTaken: AlertAction,
    val timestamp: Long = System.currentTimeMillis(),
    val isSelfTest: Boolean = false
)

@Entity(tableName = "managed_numbers")
data class BlockedNumberEntity(
    @PrimaryKey val phoneNumber: String,
    val label: String = "",
    val carrier: String = "",
    val listType: NumberListType = NumberListType.BLOCKED,
    val blockPreRing: Boolean = true,
    val addedAt: Long = System.currentTimeMillis(),
    val hitCount: Int = 0
)

@Entity(tableName = "filter_rules")
data class FilterRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val keyword: String,
    val category: String,
    val carrierScope: String = "All",
    val isEnabled: Boolean = true,
    val isBuiltIn: Boolean = false
)
