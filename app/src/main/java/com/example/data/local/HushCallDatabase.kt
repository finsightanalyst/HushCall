package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters

class HushCallTypeConverters {
    @TypeConverter
    fun fromAlertSource(value: AlertSource): String = value.name

    @TypeConverter
    fun toAlertSource(value: String): AlertSource =
        runCatching { AlertSource.valueOf(value) }.getOrDefault(AlertSource.NOTIFICATION)

    @TypeConverter
    fun fromAlertAction(value: AlertAction): String = value.name

    @TypeConverter
    fun toAlertAction(value: String): AlertAction =
        runCatching { AlertAction.valueOf(value) }.getOrDefault(AlertAction.LOGGED_ONLY)

    @TypeConverter
    fun fromListType(value: NumberListType): String = value.name

    @TypeConverter
    fun toListType(value: String): NumberListType =
        runCatching { NumberListType.valueOf(value) }.getOrDefault(NumberListType.BLOCKED)
}

@Database(
    entities = [
        InterceptedAlertEntity::class,
        BlockedNumberEntity::class,
        FilterRuleEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(HushCallTypeConverters::class)
abstract class HushCallDatabase : RoomDatabase() {
    abstract fun alertDao(): InterceptedAlertDao
    abstract fun blockedNumberDao(): BlockedNumberDao
    abstract fun filterRuleDao(): FilterRuleDao

    companion object {
        @Volatile
        private var INSTANCE: HushCallDatabase? = null

        val DEFAULT_FILTER_RULES: List<FilterRuleEntity> = listOf(
            // Airtel / Jio / Vi / BSNL India carrier spam alert phrases
            FilterRuleEntity(keyword = "suspected spam", category = "Carrier Alert", carrierScope = "All", isBuiltIn = true),
            FilterRuleEntity(keyword = "spam likely", category = "Carrier Alert", carrierScope = "All", isBuiltIn = true),
            FilterRuleEntity(keyword = "airtel spam", category = "Carrier Alert", carrierScope = "Airtel", isBuiltIn = true),
            FilterRuleEntity(keyword = "jio spam", category = "Carrier Alert", carrierScope = "Jio", isBuiltIn = true),
            FilterRuleEntity(keyword = "vi spam", category = "Carrier Alert", carrierScope = "Vi", isBuiltIn = true),
            FilterRuleEntity(keyword = "bsnl spam", category = "Carrier Alert", carrierScope = "BSNL", isBuiltIn = true),
            FilterRuleEntity(keyword = "suspected telemarketer", category = "Telemarketing", carrierScope = "All", isBuiltIn = true),
            FilterRuleEntity(keyword = "telemarketer", category = "Telemarketing", carrierScope = "All", isBuiltIn = true),
            FilterRuleEntity(keyword = "promotional call", category = "Telemarketing", carrierScope = "All", isBuiltIn = true),
            FilterRuleEntity(keyword = "unsolicited commercial", category = "Telemarketing", carrierScope = "All", isBuiltIn = true),
            FilterRuleEntity(keyword = "potential spam", category = "Dialer Alert", carrierScope = "All", isBuiltIn = true),
            FilterRuleEntity(keyword = "scam likely", category = "Dialer Alert", carrierScope = "All", isBuiltIn = true),
            FilterRuleEntity(keyword = "fraud risk", category = "Dialer Alert", carrierScope = "All", isBuiltIn = true),
            FilterRuleEntity(keyword = "reported as spam", category = "Dialer Alert", carrierScope = "All", isBuiltIn = true),
            FilterRuleEntity(keyword = "network alert: spam", category = "Carrier Alert", carrierScope = "All", isBuiltIn = true),
            FilterRuleEntity(keyword = "dnd violation", category = "TRAI / DND", carrierScope = "All", isBuiltIn = true)
        )

        fun getInstance(context: Context): HushCallDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    HushCallDatabase::class.java,
                    "hushcall.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
