package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface InterceptedAlertDao {
    @Query("SELECT * FROM intercepted_alerts ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<InterceptedAlertEntity>>

    @Query("SELECT * FROM intercepted_alerts ORDER BY timestamp DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<InterceptedAlertEntity>>

    @Query("SELECT * FROM intercepted_alerts ORDER BY timestamp DESC")
    suspend fun getAllOnce(): List<InterceptedAlertEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(alert: InterceptedAlertEntity): Long

    @Query("DELETE FROM intercepted_alerts WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM intercepted_alerts")
    suspend fun clearAll()
}

@Dao
interface BlockedNumberDao {
    @Query("SELECT * FROM managed_numbers ORDER BY addedAt DESC")
    fun observeAll(): Flow<List<BlockedNumberEntity>>

    @Query("SELECT * FROM managed_numbers")
    suspend fun getAllOnce(): List<BlockedNumberEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: BlockedNumberEntity)

    @Query("DELETE FROM managed_numbers WHERE phoneNumber = :phoneNumber")
    suspend fun deleteByNumber(phoneNumber: String)

    @Query("UPDATE managed_numbers SET hitCount = hitCount + 1 WHERE phoneNumber = :phoneNumber")
    suspend fun incrementHitCount(phoneNumber: String)
}

@Dao
interface FilterRuleDao {
    @Query("SELECT * FROM filter_rules ORDER BY isBuiltIn ASC, id ASC")
    fun observeAll(): Flow<List<FilterRuleEntity>>

    @Query("SELECT * FROM filter_rules WHERE isEnabled = 1")
    suspend fun getEnabledOnce(): List<FilterRuleEntity>

    @Query("SELECT COUNT(*) FROM filter_rules")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(rules: List<FilterRuleEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(rule: FilterRuleEntity): Long

    @Query("UPDATE filter_rules SET isEnabled = :enabled WHERE id = :id")
    suspend fun setEnabled(id: Long, enabled: Boolean)

    @Query("DELETE FROM filter_rules WHERE id = :id")
    suspend fun deleteById(id: Long)
}
