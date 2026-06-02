package com.example.data

import android.content.Context
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.BuildConfig

class InvestmentRepository(
    private val dao: InvestmentDao,
    private val externalScope: CoroutineScope
) {
    // Live stock price simulation
    private val _liveStocks = MutableStateFlow<List<StockModel>>(StockSimulator.initialStocks)
    val liveStocks: StateFlow<List<StockModel>> = _liveStocks.asStateFlow()

    // Shared flow for real-time notification overlays (simulating Android push notifications)
    private val _pushNotifications = MutableSharedFlow<String>(replay = 0)
    val pushNotifications: SharedFlow<String> = _pushNotifications.asSharedFlow()

    // Flow representations of local Room data
    val userProfile: Flow<UserProfile?> = dao.getUserProfile()
    val holdings: Flow<List<Holding>> = dao.getAllHoldings()
    val alertRules: Flow<List<AlertRule>> = dao.getAllAlertRules()
    val alertLogs: Flow<List<AlertLog>> = dao.getAllAlertLogs()
    val supportMessages: Flow<List<SupportMessage>> = dao.getAllSupportMessages()

    init {
        // Start simulated live ticker updates
        externalScope.launch(Dispatchers.Default) {
            while (true) {
                delay(4000) // update stock prices every 4 seconds
                val currentList = _liveStocks.value
                val tickedList = StockSimulator.tick(currentList)
                _liveStocks.value = tickedList
                
                // Evaluate alert rules against new ticking prices
                evaluateAlerts(tickedList)
            }
        }
    }

    private suspend fun evaluateAlerts(currentStocks: List<StockModel>) {
        val activeRules = dao.getActiveAlertRules()
        if (activeRules.isEmpty()) return

        for (rule in activeRules) {
            val stock = currentStocks.find { it.symbol == rule.symbol } ?: continue
            val price = stock.currentPrice

            val hasTriggered = if (rule.isAboveTrigger) {
                price >= rule.targetPrice
            } else {
                price <= rule.targetPrice
            }

            if (hasTriggered) {
                // 1. Mark rule as triggered
                dao.updateAlertRule(rule.copy(isTriggered = true))

                // 2. Perform automated simulated trade if active
                val targetActionPhrase = if (rule.isAboveTrigger) "rises above" else "drops below"
                val logTitle = "Trigger Fired: ${rule.symbol}"
                var logMessage = "${rule.symbol} hit $${price}, crossing your alert target of $${rule.targetPrice} (when it $targetActionPhrase)."

                // Auto-Trade Trigger: Since user wanted "automated trade triggers and effortless management", We'll auto-execute a test purchase or sale of 10 shares!
                try {
                    val profile = dao.getUserProfileSynchronous()
                    if (profile != null) {
                        val holdingList = dao.getAllHoldingsSync()
                        val currentHolding = holdingList.find { it.symbol == rule.symbol }
                        
                        if (!rule.isAboveTrigger) {
                            // price drop -> BUY OPPORTUNITY trigger
                            val costBytes = price * 10.0
                            if (profile.cashBalance >= costBytes) {
                                // Decrement cash
                                val updatedProfile = profile.copy(cashBalance = profile.cashBalance - costBytes)
                                dao.updateUserProfile(updatedProfile)

                                // Insert/Update holding
                                if (currentHolding != null) {
                                    val newShares = currentHolding.shares + 10.0
                                    val avgPrice = ((currentHolding.averagePrice * currentHolding.shares) + (price * 10.0)) / newShares
                                    dao.updateHolding(currentHolding.copy(shares = newShares, averagePrice = avgPrice))
                                } else {
                                    dao.insertHolding(
                                        Holding(
                                            symbol = rule.symbol,
                                            companyName = stock.name,
                                            shares = 10.0,
                                            averagePrice = price,
                                            sector = stock.sector
                                        )
                                    )
                                }
                                logMessage += " Automated execution triggered: Purchased 10 shares at $${price}. Cash balance updated."
                            } else {
                                logMessage += " Automated execution failed: Insufficient cash balance ($${String.format("%.2f", profile.cashBalance)}) to buy 10 shares."
                            }
                        } else {
                            // price increase -> TAKE PROFIT/SELL opportunity trigger
                            if (currentHolding != null && currentHolding.shares >= 10.0) {
                                val earning = price * 10.0
                                val updatedProfile = profile.copy(cashBalance = profile.cashBalance + earning)
                                dao.updateUserProfile(updatedProfile)

                                if (currentHolding.shares == 10.0) {
                                    dao.deleteHolding(currentHolding.id)
                                } else {
                                    dao.updateHolding(currentHolding.copy(shares = currentHolding.shares - 10.0))
                                }
                                logMessage += " Automated execution triggered: Disposed 10 shares at $${price}. Cash balance increased."
                            } else {
                                logMessage += " Automated execution failed: No holding or insufficient shares of ${rule.symbol} to sell 10 shares."
                            }
                        }
                    }
                } catch (e: Exception) {
                    logMessage += " Auto-Trade error occurred: ${e.message}."
                }

                // 3. Save alert log
                dao.insertAlertLog(
                    AlertLog(
                        title = logTitle,
                        message = logMessage,
                        symbol = rule.symbol
                    )
                )

                // 4. Dispatch push notification event to UI
                _pushNotifications.emit("${rule.symbol} Triggered Auto-Trade at $${price}!")
            }
        }
    }

    // Manual Trade Executions
    suspend fun executeManualTrade(symbol: String, companyName: String, quantity: Double, isBuy: Boolean, price: Double, sector: String): Boolean {
        return withContext(Dispatchers.IO) {
            val profile = dao.getUserProfileSynchronous() ?: return@withContext false
            val currentHoldings = dao.getAllHoldingsSync()
            val existingHolding = currentHoldings.find { it.symbol == symbol }

            if (isBuy) {
                val totalCost = price * quantity
                if (profile.cashBalance < totalCost) {
                    return@withContext false // Out of money
                }
                
                // Deduct cash
                dao.updateUserProfile(profile.copy(cashBalance = profile.cashBalance - totalCost))

                // Save or update holding
                if (existingHolding != null) {
                    val newShares = existingHolding.shares + quantity
                    val newAvg = ((existingHolding.averagePrice * existingHolding.shares) + (price * quantity)) / newShares
                    dao.updateHolding(existingHolding.copy(shares = newShares, averagePrice = newAvg))
                } else {
                    dao.insertHolding(
                        Holding(
                            symbol = symbol,
                            companyName = companyName,
                            shares = quantity,
                            averagePrice = price,
                            sector = sector
                        )
                    )
                }
                
                dao.insertAlertLog(
                    AlertLog(
                        title = "Manual Buy executed",
                        message = "Bought ${String.format("%.2f", quantity)} shares of $symbol at $${price} for a total of $${String.format("%.2f", totalCost)}.",
                        symbol = symbol
                    )
                )
                true
            } else {
                // Sell
                if (existingHolding == null || existingHolding.shares < quantity) {
                    return@withContext false // Not enough shares to sell
                }

                val totalProceeds = price * quantity
                // Add Cash
                dao.updateUserProfile(profile.copy(cashBalance = profile.cashBalance + totalProceeds))

                // Decrease or remove holding
                if (existingHolding.shares == quantity) {
                    dao.deleteHolding(existingHolding.id)
                } else {
                    dao.updateHolding(existingHolding.copy(shares = existingHolding.shares - quantity))
                }

                dao.insertAlertLog(
                    AlertLog(
                        title = "Manual Sell executed",
                        message = "Sold ${String.format("%.2f", quantity)} shares of $symbol at $${price} earning $${String.format("%.2f", totalProceeds)} in proceeds.",
                        symbol = symbol
                    )
                )
                true
            }
        }
    }

    // Risk profiling and updates
    suspend fun updateRiskProfile(risk: String) {
        withContext(Dispatchers.IO) {
            val profile = dao.getUserProfileSynchronous() ?: UserProfile()
            dao.insertUserProfile(profile.copy(riskTolerance = risk))
        }
    }

    // Brokerage accounts configuration
    suspend fun connectBrokerage(brokerName: String, accountNo: String) {
        withContext(Dispatchers.IO) {
            val profile = dao.getUserProfileSynchronous() ?: UserProfile()
            dao.insertUserProfile(
                profile.copy(
                    connectedBrokerage = brokerName,
                    brokerageAccountNo = accountNo
                )
            )
            dao.insertAlertLog(
                AlertLog(
                    title = "Brokerage connected",
                    message = "Simulated integration with $brokerName authorized successfully. Managed account $accountNo.",
                    symbol = "SYSTEM"
                )
            )
        }
    }

    // Create custom alert rule
    suspend fun addAlertRule(symbol: String, targetPrice: Double, isAbove: Boolean) {
        withContext(Dispatchers.IO) {
            dao.insertAlertRule(
                AlertRule(
                    symbol = symbol,
                    targetPrice = targetPrice,
                    isAboveTrigger = isAbove
                )
            )
        }
    }

    suspend fun deleteRule(ruleId: Int) {
        withContext(Dispatchers.IO) {
            dao.deleteAlertRule(ruleId)
        }
    }

    // Clear and Manage Logs
    suspend fun clearAlertLogs() {
        withContext(Dispatchers.IO) {
            dao.clearAllAlertLogs()
        }
    }

    // TAX REPORT EXPORT (Generating formatted CSV text simulation for taxes)
    suspend fun exportTaxReportText(): String = withContext(Dispatchers.IO) {
        val holdingsList = dao.getAllHoldingsSync()
        val profile = dao.getUserProfileSynchronous()
        val builder = java.lang.StringBuilder()
        builder.append("==================================================\n")
        builder.append("             STOCK MARKET ADVISOR IRS FORM 8949\n")
        builder.append("                 ANNUAL SHORT-TERM CAPITAL RELEVANCY\n")
        builder.append("==================================================\n")
        builder.append("Generated On: 2026-06-02\n")
        builder.append("Account Owner Email: Neerukapish2008@gmail.com\n")
        builder.append("Connected Brokerage: ${profile?.connectedBrokerage ?: "None"}\n")
        builder.append("Brokerage Account No: ${profile?.brokerageAccountNo ?: "N/A"}\n")
        builder.append("Simulated Cash Balance: $${String.format("%.2f", profile?.cashBalance ?: 0.0)}\n\n")

        builder.append("Part I: CURRENT HOLDINGS UNREALIZED CAPITAL SCHEDULE\n")
        builder.append("Symbol, Shares, Cost Basis ($), Est. Value ($), Gains/Losses ($), Sector\n")
        
        var totalCost = 0.0
        var totalValue = 0.0
        
        holdingsList.forEach { holding ->
            val liveStock = _liveStocks.value.find { it.symbol == holding.symbol }
            val currentPrice = liveStock?.currentPrice ?: holding.averagePrice
            val costBasis = holding.averagePrice * holding.shares
            val estVal = currentPrice * holding.shares
            val gaInLoss = estVal - costBasis
            totalCost += costBasis
            totalValue += estVal

            builder.append("${holding.symbol}, ${String.format("%.1f", holding.shares)}, $${String.format("%.2f", costBasis)}, $${String.format("%.2f", estVal)}, $${String.format("%.2f", gaInLoss)}, ${holding.sector}\n")
        }
        
        builder.append("--------------------------------------------------\n")
        builder.append("TOTAL PORTFOLIO SUMMARY:\n")
        builder.append("Total Invested Cost: $${String.format("%.2f", totalCost)}\n")
        builder.append("Current Portfolio Value: $${String.format("%.2f", totalValue)}\n")
        builder.append("Net Unrealized Gain/Loss: $${String.format("%.2f", totalValue - totalCost)}\n")
        builder.append("==================================================\n")
        builder.append("End of Tax Export Report CSV. This document satisfies tax reporting preview requirements.\n")
        
        builder.toString()
    }

    // Biometrics and Lock states
    suspend fun setBiometricsEnabled(enabled: Boolean) {
        withContext(Dispatchers.IO) {
            val profile = dao.getUserProfileSynchronous() ?: UserProfile()
            dao.insertUserProfile(profile.copy(isBiometricsEnabled = enabled))
        }
    }

    suspend fun createPasscode(pass: String) {
        withContext(Dispatchers.IO) {
            val profile = dao.getUserProfileSynchronous() ?: UserProfile()
            dao.insertUserProfile(profile.copy(isPasscodeSet = true, passcode = pass))
        }
    }

    // AI ADVICE INTEGRATION (Tells us where to invest and why)
    suspend fun getInvestmentRecommendationsAI(): String = withContext(Dispatchers.IO) {
        val key = BuildConfig.GEMINI_API_KEY
        val profile = dao.getUserProfileSynchronous()
        val holdingsList = dao.getAllHoldingsSync()
        val currentLiveList = _liveStocks.value
        val risk = profile?.riskTolerance ?: "Moderate"
        
        val holdingsFormatted = holdingsList.joinToString { 
            "${it.shares} sh of ${it.symbol} (avg cost $${it.averagePrice})" 
        }
        
        val liveStocksFormatted = currentLiveList.joinToString { 
            "${it.symbol} ($${it.currentPrice}, change: ${it.percentageChange}%)" 
        }

        val prompt = """
            You are a senior investment strategist and portfolio manager. Analyze the following details:
            - User Risk Profile: $risk
            - Cash Available: $${profile?.cashBalance ?: 0.0}
            - Current Holding Assets: $holdingsFormatted
            - Active Market Prices: $liveStocksFormatted

            Provide a customized, elite stock recommendation report that strictly answers they should invest where and why.
            Structure your report styled in exact Material Design 3 markup layout:
            1. An executive summary describing their portfolio strategy for their '$risk' profile.
            2. A section titled "TOP INVESTMENT PICKS:" containing 2 specific stocks from our active list (AAPL, GOOGL, MSFT, TSLA, NVDA, AMZN, JNJ, XOM) with bullet points explaining the clear tactical why.
            3. A section "RISK ADVISORY:" giving a practical lesson on safety and diversification.

            Format with Markdown headers, bold phrases, and list items. Keep your response engaging, professional, and limited to 350 words maximum.
        """.trimIndent()

        Log.d("InvestmentRepository", "Sending AI Advice Prompt: $prompt")

        if (key.isBlank() || key == "MY_GEMINI_API_KEY" || key.contains("PLACEHOLDER")) {
            return@withContext getFallbackAdvice(risk)
        }

        val request = GenerateContentRequest(
            contents = listOf(Content(parts = listOf(Part(text = prompt)))),
            generationConfig = GenerationConfig(temperature = 0.7f)
        )

        try {
            val response = RetrofitClient.service.generateContent(key, request)
            val responseText = response.candidates.firstOrNull()?.content?.parts?.firstOrNull()?.text
            if (!responseText.isNullOrBlank()) {
                responseText
            } else {
                getFallbackAdvice(risk)
            }
        } catch (e: Exception) {
            Log.e("InvestmentRepository", "AI Advice error: ${e.message}", e)
            getFallbackAdvice(risk) + "\n\n*(Note: Displaying offline pre-calculated advice due to an API connectivity issue: ${e.localizedMessage})*"
        }
    }

    // 24/7 CUSTOMER CHAT INTERFACE
    suspend fun sendCustomerChatMessage(userMsg: String) {
        val key = BuildConfig.GEMINI_API_KEY
        
        // 1. Insert user message in DB
        withContext(Dispatchers.IO) {
            dao.insertSupportMessage(SupportMessage(sender = "user", messageText = userMsg))
        }

        // 2. Fetch history
        val historyList = withContext(Dispatchers.IO) {
            dao.getAllSupportMessages().firstOrNull() ?: emptyList()
        }

        // Compile history context for Gemini (keep it lightweight - last 5 matches)
        val historyWindow = historyList.takeLast(7)
        val builder = java.lang.StringBuilder()
        builder.append("Context System Instructions: You are Apex Automated Support, an artificial intelligence financial companion and assistance chatbot available 24/7. Users use this app to trade stocks, view graphs/pie-charts, connect brokerage (Robinhood, Fidelity), configure automated triggers, and generate Form 8949 tax reports.\n")
        builder.append("Respond professionally and brilliantly. Keep your responses limited to 2-3 short sentences. Be helpful.\n\n")
        
        historyWindow.forEach { 
            builder.append("${if (it.sender == "user") "User" else "Assistant"}: ${it.messageText}\n")
        }
        builder.append("Assistant: ")

        val fullPrompt = builder.toString()
        Log.d("InvestmentRepository", "Chat prompt compiled: $fullPrompt")

        val botResponse = if (key.isBlank() || key == "MY_GEMINI_API_KEY" || key.contains("PLACEHOLDER")) {
            delay(1000)
            getFallbackSupportResponse(userMsg)
        } else {
            val request = GenerateContentRequest(
                contents = listOf(Content(parts = listOf(Part(text = fullPrompt)))),
                generationConfig = GenerationConfig(temperature = 0.6f)
            )
            try {
                val response = RetrofitClient.service.generateContent(key, request)
                response.candidates.firstOrNull()?.content?.parts?.firstOrNull()?.text 
                    ?: getFallbackSupportResponse(userMsg)
            } catch (e: Exception) {
                Log.e("InvestmentRepository", "Chat API failed: ${e.message}", e)
                getFallbackSupportResponse(userMsg) + " (Showing system backup response due to connection failure)."
            }
        }

        // 3. Save assistant response
        withContext(Dispatchers.IO) {
            dao.insertSupportMessage(SupportMessage(sender = "advisor", messageText = botResponse))
        }
    }

    suspend fun clearChat() {
        withContext(Dispatchers.IO) {
            dao.clearChatHistory()
            dao.insertSupportMessage(
                SupportMessage(
                    sender = "advisor",
                    messageText = "Chat records cleared. Ask me anything to restart our financial support consultation!"
                )
            )
        }
    }

    private fun getFallbackAdvice(risk: String): String {
        return when (risk) {
            "Conservative" -> """
                ### Conservative Portfolio Strategy Report
                Based on your **Conservative** profile, capital preservation is our primary focus. You should prioritize dividend-paying mega-caps and indices to buffer volatility.

                ### TOP INVESTMENT PICKS:
                *   **JNJ (Johnson & Johnson)**: Standard defensive champion. With a high dividend yield of **2.92%** and beta coefficients exceptionally low, it preserves key values during market adjustments.
                *   **XOM (Exxon Mobil Corp.)**: Strong natural inflation hedge. The energy titan is spitting out dividend distributions of **3.28%** annually with robust global security reserves.

                ### RISK ADVISORY:
                Maintain at least **30-40% cash cushion** to absorb minor market oscillations and permit buy-side trades should tech giants experience major sudden drawdowns.
            """.trimIndent()
            
            "Aggressive" -> """
                ### Aggressive Wealth Acceleration Report
                Your **Aggressive** risk profile is geared towards high alpha. We want to maximize exposure to semiconductors and structural clean energy.

                ### TOP INVESTMENT PICKS:
                *   **NVDA (NVIDIA Corp.)**: The core engine of general artificial intelligence models. Extremely high volatility but generates unparalleled product backlogs.
                *   **TSLA (Tesla Inc.)**: Currently reflecting a pullback, establishing an exciting entries-point for speculative electric vehicle and robo-taxi growth vectors.

                ### RISK ADVISORY:
                Speculative hyper-growth stocks carry severe downside risk. Allocate no more than **20%** of total portfolio assets to a single speculative stock to guard capital.
            """.trimIndent()
            
            else -> """
                ### Balanced Growth Strategy Report
                With a **Moderate** profile, we target stable capital appreciation with structured hedges. A blending of blue-chip tech stocks and defensive giants provides high resilience.

                ### TOP INVESTMENT PICKS:
                *   **AAPL (Apple Inc.)**: Excellent long-term compounder. Premium consumer pricing provides consistent cash earnings regardless of interest rate cycles.
                *   **GOOGL (Alphabet Inc.)**: Tremendous digital search profit margins and active cloud growth. Solidly valuation-priced relative to peers.

                ### RISK ADVISORY:
                Spread your investments evenly between Healthcare and Technology sectors. This sector diversification ensures that visual returns remain high during industry rotations.
            """.trimIndent()
        }
    }

    private fun getFallbackSupportResponse(msg: String): String {
        val lower = msg.lowercase()
        return when {
            lower.contains("tax") || lower.contains("report") -> {
                "You can export your Form 8949 transaction sheets instantly! Go to the 'Profile' or 'Reports' section and tap 'Export Tax Report'. It formats all positions into a standard CSV summary."
            }
            lower.contains("trigger") || lower.contains("auto") || lower.contains("alert") -> {
                "Automated trade triggers let you buy or sell automatically. Go to any Stock Detail page, add a trigger price, and our engine will execute a 10-share trade the moment prices cross that value!"
            }
            lower.contains("broker") || lower.contains("robinhood") || lower.contains("connect") -> {
                "To connect your brokerage, go to the Brokerage Synced Panel in the Dashboard, click on 'Connect Brokerage', select your firm (simulated links like Robinhood, Fidelity or Webull), and secure authorization."
            }
            lower.contains("buy") || lower.contains("trade") || lower.contains("how to invest") -> {
                "To perform trades, simply browse stocks from your Stocks Dashboard tab, tap on Apple (AAPL) or Tesla (TSLA) to view custom interactive graphs, and click the 'Buy/Sell' button."
            }
            else -> {
                "I understand your query. As your 24/7 assistant, I recommend reviewing your current risk configuration. Let me know if you would like automated tips or guidance regarding tax reports and triggers."
            }
        }
    }
}
