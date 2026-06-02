package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        UserProfile::class,
        Holding::class,
        AlertRule::class,
        AlertLog::class,
        SupportMessage::class
    ],
    version = 1,
    exportSchema = false
)
abstract class InvestmentDatabase : RoomDatabase() {
    abstract fun dao(): InvestmentDao

    companion object {
        @Volatile
        private var INSTANCE: InvestmentDatabase? = null

        fun getDatabase(context: Context, scope: CoroutineScope): InvestmentDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    InvestmentDatabase::class.java,
                    "investment_database"
                )
                    .addCallback(DatabaseCallback(scope))
                    .build()
                INSTANCE = instance
                instance
            }
        }

        private class DatabaseCallback(
            private val scope: CoroutineScope
        ) : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                INSTANCE?.let { database ->
                    scope.launch(Dispatchers.IO) {
                        populateDatabase(database.dao())
                    }
                }
            }

            suspend fun populateDatabase(dao: InvestmentDao) {
                // Initialize default user profile
                dao.insertUserProfile(
                    UserProfile(
                        id = 1,
                        isBiometricsEnabled = false,
                        isPasscodeSet = true,
                        passcode = "1234", // Simple default passcode for easy user login
                        riskTolerance = "Moderate",
                        connectedBrokerage = "Robinhood",
                        brokerageAccountNo = "APEX-592-9382",
                        cashBalance = 65000.0 // Leaves $35,000 invested
                    )
                )

                // Initialize default holdings for instant visual graphs and charts
                dao.insertHolding(
                    Holding(
                        symbol = "AAPL",
                        companyName = "Apple Inc.",
                        shares = 100.0,
                        averagePrice = 175.50,
                        sector = "Tech"
                    )
                )
                dao.insertHolding(
                    Holding(
                        symbol = "GOOGL",
                        companyName = "Alphabet Inc.",
                        shares = 50.0,
                        averagePrice = 145.00,
                        sector = "Tech"
                    )
                )
                dao.insertHolding(
                    Holding(
                        symbol = "MSFT",
                        companyName = "Microsoft Corp.",
                        shares = 25.0,
                        averagePrice = 380.20,
                        sector = "Tech"
                    )
                )
                dao.insertHolding(
                    Holding(
                        symbol = "JNJ",
                        companyName = "Johnson & Johnson",
                        shares = 40.0,
                        averagePrice = 155.10,
                        sector = "Healthcare"
                    )
                )
                dao.insertHolding(
                    Holding(
                        symbol = "XOM",
                        companyName = "Exxon Mobil Corp.",
                        shares = 60.0,
                        averagePrice = 102.30,
                        sector = "Energy"
                    )
                )

                // Initialize a default welcome message from our assistant
                dao.insertSupportMessage(
                    SupportMessage(
                        sender = "advisor",
                        messageText = "Welcome to your Stock Market Advisor Chat! I am your 24/7 financial assistant. Ask me anything about your current portfolio allocation, stock tips, or where to invest based on your general risk profile."
                    )
                )

                // Add a few initial alert histories
                dao.insertAlertLog(
                    AlertLog(
                        title = "Portfolio Setup",
                        message = "Your simulated brokerage account with Robinhood has been pre-connected successfully! You have $100,000 in starting buying power.",
                        symbol = "SYSTEM"
                    )
                )
            }
        }
    }
}
