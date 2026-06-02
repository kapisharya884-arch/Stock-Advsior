package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_profile")
data class UserProfile(
    @PrimaryKey val id: Int = 1,
    val isBiometricsEnabled: Boolean = false,
    val isPasscodeSet: Boolean = false,
    val passcode: String = "",
    val riskTolerance: String = "Moderate", // "Conservative", "Moderate", "Aggressive"
    val connectedBrokerage: String = "", // "Robinhood", "Fidelity", "E*TRADE", "Webull", or Empty
    val brokerageAccountNo: String = "",
    val cashBalance: Double = 100000.0 // Starting simulated cash
)

@Entity(tableName = "holdings")
data class Holding(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val symbol: String,
    val companyName: String,
    val shares: Double,
    val averagePrice: Double,
    val sector: String, // Tech, Healthcare, Finance, Energy, Consumer
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "alert_rules")
data class AlertRule(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val symbol: String,
    val targetPrice: Double,
    val isAboveTrigger: Boolean, // if true: trigger when price goes above target, if false: below
    val isTriggered: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "alert_logs")
data class AlertLog(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val message: String,
    val symbol: String,
    val isRead: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "support_messages")
data class SupportMessage(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val sender: String, // "user" or "advisor"
    val messageText: String,
    val timestamp: Long = System.currentTimeMillis()
)
