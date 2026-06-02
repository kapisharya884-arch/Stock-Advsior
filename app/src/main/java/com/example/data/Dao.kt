package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface InvestmentDao {
    // User Profile
    @Query("SELECT * FROM user_profile WHERE id = 1 LIMIT 1")
    fun getUserProfile(): Flow<UserProfile?>

    @Query("SELECT * FROM user_profile WHERE id = 1 LIMIT 1")
    suspend fun getUserProfileSynchronous(): UserProfile?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUserProfile(profile: UserProfile)

    @Update
    suspend fun updateUserProfile(profile: UserProfile)

    // Holdings
    @Query("SELECT * FROM holdings ORDER BY symbol ASC")
    fun getAllHoldings(): Flow<List<Holding>>

    @Query("SELECT * FROM holdings ORDER BY symbol ASC")
    suspend fun getAllHoldingsSync(): List<Holding>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHolding(holding: Holding)

    @Update
    suspend fun updateHolding(holding: Holding)

    @Query("DELETE FROM holdings WHERE id = :id")
    suspend fun deleteHolding(id: Int)

    @Query("DELETE FROM holdings WHERE symbol = :symbol")
    suspend fun deleteHoldingBySymbol(symbol: String)

    // Alert Rules
    @Query("SELECT * FROM alert_rules ORDER BY timestamp DESC")
    fun getAllAlertRules(): Flow<List<AlertRule>>

    @Query("SELECT * FROM alert_rules WHERE isTriggered = 0")
    suspend fun getActiveAlertRules(): List<AlertRule>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAlertRule(rule: AlertRule)

    @Update
    suspend fun updateAlertRule(rule: AlertRule)

    @Query("DELETE FROM alert_rules WHERE id = :id")
    suspend fun deleteAlertRule(id: Int)

    // Alert Logs
    @Query("SELECT * FROM alert_logs ORDER BY timestamp DESC")
    fun getAllAlertLogs(): Flow<List<AlertLog>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAlertLog(log: AlertLog)

    @Query("UPDATE alert_logs SET isRead = 1 WHERE id = :id")
    suspend fun markAlertAsRead(id: Int)

    @Query("DELETE FROM alert_logs")
    suspend fun clearAllAlertLogs()

    // Support Messages
    @Query("SELECT * FROM support_messages ORDER BY timestamp ASC")
    fun getAllSupportMessages(): Flow<List<SupportMessage>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSupportMessage(message: SupportMessage)

    @Query("DELETE FROM support_messages")
    suspend fun clearChatHistory()
}
