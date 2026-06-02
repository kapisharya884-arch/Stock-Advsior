package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AlertLog
import com.example.data.AlertRule
import com.example.data.Holding
import com.example.data.InvestmentDatabase
import com.example.data.InvestmentRepository
import com.example.data.StockModel
import com.example.data.UserProfile
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class Screen {
    AUTH,
    DASHBOARD,
    STOCK_DETAIL,
    ADVISOR,
    SUPPORT,
    TAX_REPORT,
    ALERTS_MGR
}

class InvestmentViewModel(application: Application) : AndroidViewModel(application) {
    private val db = InvestmentDatabase.getDatabase(application, viewModelScope)
    val repository = InvestmentRepository(db.dao(), viewModelScope)

    // Screen navigation
    private val _currentScreen = MutableStateFlow(Screen.AUTH)
    val currentScreen: StateFlow<Screen> = _currentScreen.asStateFlow()

    // Selected stock for details
    private val _selectedStock = MutableStateFlow<StockModel?>(null)
    val selectedStock: StateFlow<StockModel?> = _selectedStock.asStateFlow()

    // Authorized State for security
    private val _isAuthorized = MutableStateFlow(false)
    val isAuthorized: StateFlow<Boolean> = _isAuthorized.asStateFlow()
    
    // Quick-unlock dialog state
    private val _showBiometricsDialog = MutableStateFlow(false)
    val showBiometricsDialog: StateFlow<Boolean> = _showBiometricsDialog.asStateFlow()

    // Passcode entry buffer
    private val _enteredPasscode = MutableStateFlow("")
    val enteredPasscode: StateFlow<String> = _enteredPasscode.asStateFlow()

    // Live active visual push notification for app overlay
    private val _activeNotification = MutableStateFlow<String?>(null)
    val activeNotification: StateFlow<String?> = _activeNotification.asStateFlow()

    // Advisory advice state
    private val _advisorAdvice = MutableStateFlow<String?>(null)
    val advisorAdvice: StateFlow<String?> = _advisorAdvice.asStateFlow()
    
    private val _isLoadingAdvice = MutableStateFlow(false)
    val isLoadingAdvice: StateFlow<Boolean> = _isLoadingAdvice.asStateFlow()

    // Support chat inputs
    private val _chatInput = MutableStateFlow("")
    val chatInput: StateFlow<String> = _chatInput.asStateFlow()
    
    private val _isSendingChat = MutableStateFlow(false)
    val isSendingChat: StateFlow<Boolean> = _isSendingChat.asStateFlow()

    // Custom alerts screen state
    private val _alertTargetPriceInput = MutableStateFlow("")
    val alertTargetPriceInput: StateFlow<String> = _alertTargetPriceInput.asStateFlow()
    
    private val _alertTypeIsAbove = MutableStateFlow(true)
    val alertTypeIsAbove: StateFlow<Boolean> = _alertTypeIsAbove.asStateFlow()

    // Tax report data state
    private val _taxReportText = MutableStateFlow<String?>(null)
    val taxReportText: StateFlow<String?> = _taxReportText.asStateFlow()
    
    private val _isGeneratingTaxReport = MutableStateFlow(false)
    val isGeneratingTaxReport: StateFlow<Boolean> = _isGeneratingTaxReport.asStateFlow()

    // Connect Brokerage form state
    private val _selectedBrokerageName = MutableStateFlow("Robinhood")
    val selectedBrokerageName: StateFlow<String> = _selectedBrokerageName.asStateFlow()

    // Exposed Flows from Repo
    val liveStocks: StateFlow<List<StockModel>> = repository.liveStocks
    val userProfile: StateFlow<UserProfile?> = repository.userProfile.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )
    val holdings: StateFlow<List<Holding>> = repository.holdings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )
    val alertRules: StateFlow<List<AlertRule>> = repository.alertRules.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )
    val alertLogs: StateFlow<List<AlertLog>> = repository.alertLogs.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )
    val supportMessages: StateFlow<List<com.example.data.SupportMessage>> = repository.supportMessages.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Derived State: Current Total Valuation (Cash Balances + Stock Values under Real-Time Prices)
    val portfolioValuation: StateFlow<PortfolioValuation> = combine(
        userProfile, holdings, liveStocks
    ) { profile, holds, stocks ->
        val cash = profile?.cashBalance ?: 0.0
        var stockValue = 0.0
        var totalInvestmentCost = 0.0
        
        holds.forEach { hold ->
            val livePrice = stocks.find { it.symbol == hold.symbol }?.currentPrice ?: hold.averagePrice
            stockValue += livePrice * hold.shares
            totalInvestmentCost += hold.averagePrice * hold.shares
        }
        PortfolioValuation(
            cash = cash,
            stocksValue = stockValue,
            totalValuation = cash + stockValue,
            totalCost = totalInvestmentCost,
            netGains = stockValue - totalInvestmentCost,
            percentageGains = if (totalInvestmentCost > 0) (stockValue - totalInvestmentCost) / totalInvestmentCost * 100.0 else 0.0
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = PortfolioValuation()
    )

    init {
        // Observe real-time alarm trigger push notifications from repository
        viewModelScope.launch {
            repository.pushNotifications.collect { message ->
                _activeNotification.value = message
                // Auto hide the slide-up push notification banner after 4.5 seconds
                kotlinx.coroutines.delay(4500)
                if (_activeNotification.value == message) {
                    _activeNotification.value = null
                }
            }
        }
    }

    // AUTH ACTIONS
    fun appendPin(digit: String) {
        if (_enteredPasscode.value.length < 4) {
            _enteredPasscode.value += digit
            if (_enteredPasscode.value.length == 4) {
                verifyPasscode()
            }
        }
    }

    fun deletePinDigit() {
        if (_enteredPasscode.value.isNotEmpty()) {
            _enteredPasscode.value = _enteredPasscode.value.dropLast(1)
        }
    }

    private fun verifyPasscode() {
        viewModelScope.launch {
            val profile = userProfile.value
            val savedPin = profile?.passcode ?: "1234" // Default populate
            if (_enteredPasscode.value == savedPin) {
                _isAuthorized.value = true
                _currentScreen.value = Screen.DASHBOARD
                _enteredPasscode.value = ""
            } else {
                // Incorrect passcode - vibrate/flash simulation
                _enteredPasscode.value = ""
                _activeNotification.value = "⚠️ Incorrect passcode! Try again."
                kotlinx.coroutines.delay(2000)
                if (_activeNotification.value == "⚠️ Incorrect passcode! Try again.") {
                    _activeNotification.value = null
                }
            }
        }
    }

    fun triggerBiometricUnlock() {
        _showBiometricsDialog.value = true
    }

    fun handleBiometricSuccess() {
        _showBiometricsDialog.value = false
        _isAuthorized.value = true
        _currentScreen.value = Screen.DASHBOARD
        viewModelScope.launch {
            _activeNotification.value = "🎯 Fingerprint verified! Authorized."
            kotlinx.coroutines.delay(3000)
            if (_activeNotification.value == "🎯 Fingerprint verified! Authorized.") {
                _activeNotification.value = null
            }
        }
    }

    fun dismissBiometricDialog() {
        _showBiometricsDialog.value = false
    }

    fun logOut() {
        _isAuthorized.value = false
        _currentScreen.value = Screen.AUTH
    }

    // NAVIGATION ACTIONS
    fun navigateTo(screen: Screen) {
        if (!_isAuthorized.value && screen != Screen.AUTH) {
            _currentScreen.value = Screen.AUTH
            return
        }
        _currentScreen.value = screen
    }

    fun selectStock(stock: StockModel) {
        _selectedStock.value = stock
        navigateTo(Screen.STOCK_DETAIL)
    }

    // STOCK TRADING ACTIONS
    fun executeOrder(quantity: Double, isBuy: Boolean, customPrice: Double? = null) {
        val stock = _selectedStock.value ?: return
        viewModelScope.launch {
            val tradePrice = customPrice ?: stock.currentPrice
            val success = repository.executeManualTrade(
                symbol = stock.symbol,
                companyName = stock.name,
                quantity = quantity,
                isBuy = isBuy,
                price = tradePrice,
                sector = stock.sector
            )
            if (success) {
                _activeNotification.value = "🎉 Order filled: ${if (isBuy) "Bought" else "Sold"} ${quantity.toInt()} shares of ${stock.symbol}!"
            } else {
                _activeNotification.value = "❌ Order rejected! Check available ${if (isBuy) "cash balance" else "shares in portfolio"}."
            }
            kotlinx.coroutines.delay(3500)
            _activeNotification.value = null
        }
    }

    // ALERT RULES ACTIONS
    fun setAlertTargetPrice(input: String) {
        _alertTargetPriceInput.value = input
    }

    fun setAlertTypeIsAbove(above: Boolean) {
        _alertTypeIsAbove.value = above
    }

    fun saveAlertRule() {
        val stock = _selectedStock.value ?: return
        val targetPriceVal = _alertTargetPriceInput.value.toDoubleOrNull() ?: return
        viewModelScope.launch {
            repository.addAlertRule(
                symbol = stock.symbol,
                targetPrice = targetPriceVal,
                isAbove = _alertTypeIsAbove.value
            )
            _alertTargetPriceInput.value = ""
            _activeNotification.value = "🔔 Custom trade trigger alerts registered for ${stock.symbol}!"
            kotlinx.coroutines.delay(3000)
            _activeNotification.value = null
        }
    }

    fun removeAlertRule(ruleId: Int) {
        viewModelScope.launch {
            repository.deleteRule(ruleId)
        }
    }

    fun clearNotifications() {
        viewModelScope.launch {
            repository.clearAlertLogs()
        }
    }

    // PROFILE SETTINGS & BROKERAGE CONNECTION
    fun updateRiskProfile(risk: String) {
        viewModelScope.launch {
            repository.updateRiskProfile(risk)
        }
    }

    fun updateBrokerage(brokerName: String, accountNo: String) {
        _selectedBrokerageName.value = brokerName
        viewModelScope.launch {
            repository.connectBrokerage(brokerName, accountNo)
        }
    }

    // REPORT EXPORTING ACTIONS
    fun generateTaxReport() {
        _isGeneratingTaxReport.value = true
        _taxReportText.value = null
        viewModelScope.launch {
            kotlinx.coroutines.delay(1200) // Aesthetic visual progress delay
            val text = repository.exportTaxReportText()
            _taxReportText.value = text
            _isGeneratingTaxReport.value = false
            _activeNotification.value = "📋 Tax Report Exported to Cache! Ready to view."
            kotlinx.coroutines.delay(3000)
            _activeNotification.value = null
        }
    }

    fun clearTaxReport() {
        _taxReportText.value = null
    }

    // AI ADVICE ACTIONS (Gemini Integration)
    fun fetchInvestmentAdvice() {
        _isLoadingAdvice.value = true
        _advisorAdvice.value = null
        viewModelScope.launch {
            val advice = repository.getInvestmentRecommendationsAI()
            _advisorAdvice.value = advice
            _isLoadingAdvice.value = false
        }
    }

    // CHAT ACTIONS (Gemini Integration)
    fun setChatInput(input: String) {
        _chatInput.value = input
    }

    fun sendChatMessage() {
        val text = _chatInput.value.trim()
        if (text.isBlank()) return
        
        _chatInput.value = ""
        _isSendingChat.value = true
        viewModelScope.launch {
            repository.sendCustomerChatMessage(text)
            _isSendingChat.value = false
        }
    }

    fun clearChatMessages() {
        viewModelScope.launch {
            repository.clearChat()
        }
    }
}

data class PortfolioValuation(
    val cash: Double = 0.0,
    val stocksValue: Double = 0.0,
    val totalValuation: Double = 0.0,
    val totalCost: Double = 0.0,
    val netGains: Double = 0.0,
    val percentageGains: Double = 0.0
)
