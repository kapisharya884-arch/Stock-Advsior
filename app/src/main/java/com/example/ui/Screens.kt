package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.ui.zIndex
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AlertLog
import com.example.data.AlertRule
import com.example.data.Holding
import com.example.data.StockModel
import kotlin.math.cos
import kotlin.math.sin

// Theme Custom Dark Colors for a stellar premium look
val DarkBackground = Color(0xFF090D16)
val DarkSurface = Color(0xFF131A2A)
val SurfaceCard = Color(0xFF1C263E)
val PrimaryAccent = Color(0xFF10B981) // Emerald Green for profits
val SecondaryAccent = Color(0xFF6366F1) // Indigo Blue
val ExpenseAccent = Color(0xFFEF4444) // Ruby Red for drops
val BorderMuted = Color(0xFF2C3B5E)
val TextPrimary = Color(0xFFF3F4F6)
val TextMuted = Color(0xFF9CA3AF)

@Composable
fun AppContent(viewModel: InvestmentViewModel) {
    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val activeNotification by viewModel.activeNotification.collectAsStateWithLifecycle()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
    ) {
        when (currentScreen) {
            Screen.AUTH -> AuthScreen(viewModel)
            Screen.DASHBOARD -> DashboardScreen(viewModel)
            Screen.STOCK_DETAIL -> StockDetailScreen(viewModel)
            Screen.ADVISOR -> AdvisorScreen(viewModel)
            Screen.SUPPORT -> SupportChatScreen(viewModel)
            Screen.TAX_REPORT -> TaxReportScreen(viewModel)
            Screen.ALERTS_MGR -> AlertsManagerScreen(viewModel)
        }

        // Global Push Notification Banner Slide-down
        AnimatedVisibility(
            visible = activeNotification != null,
            enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 48.dp, start = 16.dp, end = 16.dp)
                .zIndex(99f)
        ) {
            activeNotification?.let { msg ->
                PushNotificationBanner(message = msg)
            }
        }
    }
}

// ==========================================
// CUSTOM SUITE DRAWINGS
// ==========================================

@Composable
fun StockLineChart(
    prices: List<Double>,
    modifier: Modifier = Modifier,
    isPositive: Boolean = true
) {
    if (prices.isEmpty()) return
    val strokeColor = if (isPositive) PrimaryAccent else ExpenseAccent
    
    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height

        val maxPrice = prices.maxOrNull() ?: 1.0
        val minPrice = prices.minOrNull() ?: 0.0
        val priceRange = if (maxPrice == minPrice) 1.0 else maxPrice - minPrice

        // Points mapping
        val stepX = width / (prices.size - 1)
        val points = prices.mapIndexed { index, price ->
            val x = index * stepX
            val ratio = (price - minPrice) / priceRange
            // Subtract ratio from 1 since coordinates count from top
            val y = height - (ratio.toFloat() * (height - 20.dp.toPx()) + 10.dp.toPx())
            Offset(x, y)
        }

        // Draw horizontal grid lines
        val gridCount = 4
        for (i in 0..gridCount) {
            val gridY = 10.dp.toPx() + (height - 20.dp.toPx()) * i / gridCount
            drawLine(
                color = BorderMuted.copy(alpha = 0.5f),
                start = Offset(0f, gridY),
                end = Offset(width, gridY),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
            )
        }

        // Draw Area Fill Gradient
        val fillPath = Path().apply {
            moveTo(0f, height)
            points.forEach { lineTo(it.x, it.y) }
            lineTo(width, height)
            close()
        }
        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    strokeColor.copy(alpha = 0.25f),
                    Color.Transparent
                )
            )
        )

        // Draw line with quadratic curves (smooth path)
        val path = Path().apply {
            if (points.isNotEmpty()) {
                moveTo(points.first().x, points.first().y)
                for (i in 0 until points.size - 1) {
                    val p1 = points[i]
                    val p2 = points[i + 1]
                    val controlX = (p1.x + p2.x) / 2
                    quadraticTo(controlX, p1.y, controlX, p2.y)
                    lineTo(p2.x, p2.y)
                }
            }
        }
        drawPath(
            path = path,
            color = strokeColor,
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
        )

        // Highlight latest close
        points.lastOrNull()?.let { lastPoint ->
            drawCircle(
                color = strokeColor,
                radius = 5.dp.toPx(),
                center = lastPoint
            )
            drawCircle(
                color = TextPrimary,
                radius = 2.dp.toPx(),
                center = lastPoint
            )
        }
    }
}

@Composable
fun AssetAllocationPieChart(
    holdings: List<Holding>,
    liveStocks: List<StockModel>,
    modifier: Modifier = Modifier
) {
    // Group holdings by sector and sum evaluation
    val sectorTotals = remember(holdings, liveStocks) {
        val totals = mutableMapOf<String, Double>()
        holdings.forEach { hold ->
            val livePrice = liveStocks.find { it.symbol == hold.symbol }?.currentPrice ?: hold.averagePrice
            val value = livePrice * hold.shares
            totals[hold.sector] = (totals[hold.sector] ?: 0.0) + value
        }
        totals
    }

    val totalPortfolioVal = sectorTotals.values.sum()

    if (totalPortfolioVal == 0.0) {
        Box(
            modifier = modifier,
            contentAlignment = Alignment.Center
        ) {
            Text(
                "No asset holdings added to portfolio",
                color = TextMuted,
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )
        }
        return
    }

    // Color definitions per sector
    val sectorColors = mapOf(
        "Tech" to Color(0xFF10B981),      // Emerald
        "Healthcare" to Color(0xFF3B82F6),// Sky Blue
        "Finance" to Color(0xFFF59E0B),   // Amber
        "Energy" to Color(0xFFEF4444),    // Crimson Rose
        "Consumer" to Color(0xFF8B5CF6)   // Purple
    )

    val listSec = sectorTotals.toList()

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Draw Pie Canvas
        Canvas(
            modifier = Modifier
                .size(130.dp)
                .weight(1.2f)
        ) {
            var currentStartAngle = -90f
            
            listSec.forEach { (sector, value) ->
                val angle = (value / totalPortfolioVal * 360f).toFloat()
                val color = sectorColors[sector] ?: Color.Gray

                // Draw filled slice
                drawArc(
                    color = color,
                    startAngle = currentStartAngle,
                    sweepAngle = angle,
                    useCenter = false,
                    style = Stroke(width = 18.dp.toPx(), cap = StrokeCap.Round)
                )

                currentStartAngle += angle
            }
        }

        Spacer(modifier = Modifier.width(16.dp))

        // Sector legends
        Column(
            modifier = Modifier
                .weight(1.8f)
                .padding(vertical = 4.dp),
            verticalArrangement = Arrangement.Center
        ) {
            listSec.forEach { (sector, value) ->
                val color = sectorColors[sector] ?: Color.Gray
                val percentage = value / totalPortfolioVal * 100.0

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(color)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = sector,
                        color = TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${String.format("%.1f", percentage)}%",
                        color = TextMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

// ==========================================
// SECURITY SCREEN (AUTH)
// ==========================================

@Composable
fun AuthScreen(viewModel: InvestmentViewModel) {
    val enteredPasscode by viewModel.enteredPasscode.collectAsStateWithLifecycle()
    val showBiometricsDialog by viewModel.showBiometricsDialog.collectAsStateWithLifecycle()
    val profile by viewModel.userProfile.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Upper logo branding
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(top = 40.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(PrimaryAccent.copy(alpha = 0.15f))
                    .border(2.dp, PrimaryAccent, RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = "Shield Guard Logo",
                    tint = PrimaryAccent,
                    modifier = Modifier.size(32.dp)
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                "APEXVEST PORTFOLIO PROTECTION",
                color = TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
            Text(
                "Enter PIN passcode to decrypt secure resources",
                color = TextMuted,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 6.dp)
            )
        }

        // Pincode dots representation
        Row(
            modifier = Modifier.padding(vertical = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            for (i in 1..4) {
                val isFilled = enteredPasscode.length >= i
                val dotColor = if (isFilled) PrimaryAccent else Color.White.copy(alpha = 0.15f)
                val dotSize = if (isFilled) 18.dp else 14.dp

                Box(
                    modifier = Modifier
                        .size(dotSize)
                        .clip(CircleShape)
                        .background(dotColor)
                        .border(1.dp, PrimaryAccent.copy(alpha = 0.3f), CircleShape)
                )
            }
        }

        // Security key grid numeric keyboard
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            val keys = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf("FINGER", "0", "DEL")
            )

            keys.forEach { rowKeys ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    rowKeys.forEach { label ->
                        when (label) {
                            "FINGER" -> {
                                IconButton(
                                    onClick = { viewModel.triggerBiometricUnlock() },
                                    modifier = Modifier
                                        .size(64.dp)
                                        .testTag("fingerprint_sensor_button"),
                                    colors = IconButtonDefaults.iconButtonColors(
                                        containerColor = PrimaryAccent.copy(alpha = 0.12f)
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Lock,
                                        contentDescription = "Scan with Biometrics",
                                        tint = PrimaryAccent,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                            "DEL" -> {
                                IconButton(
                                    onClick = { viewModel.deletePinDigit() },
                                    modifier = Modifier
                                        .size(64.dp)
                                        .testTag("delete_digit_button"),
                                    colors = IconButtonDefaults.iconButtonColors(
                                        containerColor = ExpenseAccent.copy(alpha = 0.08f)
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Backspace",
                                        tint = ExpenseAccent,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                            else -> {
                                Button(
                                    onClick = { viewModel.appendPin(label) },
                                    modifier = Modifier
                                        .size(64.dp)
                                        .testTag("keypad_$label"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = SurfaceCard,
                                        contentColor = TextPrimary
                                    ),
                                    shape = CircleShape,
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Biometric scanner pop-up simulator
    if (showBiometricsDialog) {
        Dialog(onDismissRequest = { viewModel.dismissBiometricDialog() }) {
            Card(
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, PrimaryAccent.copy(alpha = 0.3f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = "Biometric pulse sensor",
                        tint = PrimaryAccent,
                        modifier = Modifier
                            .size(80.dp)
                            .clickable { viewModel.handleBiometricSuccess() }
                            .padding(8.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        "Biometric Security Scan",
                        color = TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Tap the fingerprint sensor icon to simulate biometric authorization.",
                        color = TextMuted,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 10.dp)
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    TextButton(
                        onClick = { viewModel.dismissBiometricDialog() }
                    ) {
                        Text("Cancel", color = ExpenseAccent)
                    }
                }
            }
        }
    }
}

// ==========================================
// CENTRAL PANEL (DASHBOARD)
// ==========================================

@Composable
fun DashboardScreen(viewModel: InvestmentViewModel) {
    val currentStocks by viewModel.liveStocks.collectAsStateWithLifecycle()
    val holdsList by viewModel.holdings.collectAsStateWithLifecycle()
    val valuation by viewModel.portfolioValuation.collectAsStateWithLifecycle()
    val alertLogsList by viewModel.alertLogs.collectAsStateWithLifecycle()
    val profile by viewModel.userProfile.collectAsStateWithLifecycle()
    val brokerName by viewModel.selectedBrokerageName.collectAsStateWithLifecycle()

    var showBrokerConnectionDialog by remember { mutableStateOf(false) }
    var mockBrokerAccountNoInput by remember { mutableStateOf("") }
    var showRiskProfileDialog by remember { mutableStateOf(false) }

    Scaffold(
        bottomBar = {
            BottomAppMenuBar(viewModel = viewModel, activeScreen = Screen.DASHBOARD)
        },
        containerColor = DarkBackground
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Dashboard header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "My Portfolio",
                            color = TextMuted,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = "Stock Market Advisor",
                            color = TextPrimary,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Black
                        )
                    }

                    // Log out / profile tag
                    IconButton(
                        onClick = { viewModel.logOut() }
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ExitToApp,
                            contentDescription = "Lock portfolio logs",
                            tint = ExpenseAccent
                        )
                    }
                }
            }

            // Total Portfolio Asset Card with profits/losses
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = DarkSurface),
                    border = BorderStroke(1.dp, BorderMuted),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "TOTAL ASSET VALUATION",
                            color = TextMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Text(
                                text = "$${String.format("%,.2f", valuation.totalValuation)}",
                                color = TextPrimary,
                                fontSize = 28.sp,
                                fontWeight = FontWeight.ExtraBold
                            )

                            // Gain Indicator badge
                            val sign = if (valuation.netGains >= 0.0) "+" else ""
                            val badgeColor = if (valuation.netGains >= 0.0) PrimaryAccent else ExpenseAccent
                            
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(badgeColor.copy(alpha = 0.12f))
                                    .border(1.dp, badgeColor.copy(alpha = 0.25f), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "$sign${String.format("%,.2f", valuation.netGains)} (${String.format("%.2f", valuation.percentageGains)}%)",
                                    color = badgeColor,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Divider(color = BorderMuted, modifier = Modifier.padding(vertical = 12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("BROKER LIQUID CASH", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                Text("$${String.format("%,.2f", valuation.cash)}", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("ACTIVE INVESTED", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                Text("$${String.format("%,.2f", valuation.stocksValue)}", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Pie Chart Asset Allocation Panel
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = DarkSurface),
                    border = BorderStroke(1.dp, BorderMuted),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "PORTFOLIO SECTOR ALLOCATION PIE CHART",
                            color = TextMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )
                        AssetAllocationPieChart(
                            holdings = holdsList,
                            liveStocks = currentStocks,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
            }

            // Connected Brokerage & Trading Profile
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = DarkSurface),
                    border = BorderStroke(1.dp, BorderMuted),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(SecondaryAccent.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Settings,
                                    contentDescription = "Broker Connection",
                                    tint = SecondaryAccent,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                val brokerTitle = if (profile?.connectedBrokerage.isNullOrBlank()) "No Brokerage Linked" else "${profile?.connectedBrokerage} Connected"
                                val brokerSubtitle = if (profile?.connectedBrokerage.isNullOrBlank()) "Unify trades with brokerage integrations" else "A/C: ${profile?.brokerageAccountNo}"
                                Text(
                                    text = brokerTitle,
                                    color = TextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = brokerSubtitle,
                                    color = TextMuted,
                                    fontSize = 11.sp
                                )
                            }
                        }
                        Button(
                            onClick = { showBrokerConnectionDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = SecondaryAccent),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(if (profile?.connectedBrokerage.isNullOrBlank()) "Connect" else "Sync", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Quick Tool Configuration Matrix
            item {
                Column {
                    Text(
                        "INVESTMENT ACTION MATRIX",
                        color = TextMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // AI Advice button
                        Card(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { viewModel.navigateTo(Screen.ADVISOR) },
                            colors = CardDefaults.cardColors(containerColor = DarkSurface),
                            border = BorderStroke(1.dp, BorderMuted),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Icon(Icons.Filled.Star, "Advisor", tint = PrimaryAccent, modifier = Modifier.size(24.dp))
                                Spacer(modifier = Modifier.height(10.dp))
                                Text("Ask Gemini", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                Text("Where & why to invest", color = TextMuted, fontSize = 10.sp)
                            }
                        }

                        // Alerts triggers log button
                        Card(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { viewModel.navigateTo(Screen.ALERTS_MGR) },
                            colors = CardDefaults.cardColors(containerColor = DarkSurface),
                            border = BorderStroke(1.dp, BorderMuted),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Icon(Icons.Filled.Notifications, "Alert Rule Trigger Manager", tint = SecondaryAccent, modifier = Modifier.size(24.dp))
                                Spacer(modifier = Modifier.height(10.dp))
                                Text("Set Alert Triggers", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                Text("Automated trigger prices", color = TextMuted, fontSize = 10.sp)
                            }
                        }
                    }
                }
            }

            // Real-time market tracker listing
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "LIVE MARKET RADAR",
                        color = TextMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )

                    // User Profile Settings Button
                    Surface(
                        modifier = Modifier.clickable { showRiskProfileDialog = true },
                        color = PrimaryAccent.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = "Risk: ${profile?.riskTolerance ?: "Moderate"}",
                            color = PrimaryAccent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Iterate live stock quotes
            items(currentStocks.filter { it.symbol != "BENCH" }) { stock ->
                StockWatchlistItem(
                    stock = stock,
                    onClick = { viewModel.selectStock(stock) }
                )
            }

            // Trigger log notification streams (simulates the Alerts log of notifications)
            val logTake: List<com.example.data.AlertLog> = alertLogsList.take(6)
            if (logTake.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "REAL-TIME NOTIFICATION HISTORY",
                            color = TextMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = "Clear Logs",
                            color = ExpenseAccent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable { viewModel.clearNotifications() }
                        )
                    }
                }

                items(logTake) { alertLog: com.example.data.AlertLog ->
                    AlertLogItem(alertLog)
                }
            }

            // Empty space spacer for smooth scrolling list padding
            item {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // Connect brokerage modal
    if (showBrokerConnectionDialog) {
        Dialog(onDismissRequest = { showBrokerConnectionDialog = false }) {
            Card(
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                border = BorderStroke(1.dp, BorderMuted),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "Link Brokerage Account",
                        color = TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Secure authentication integration to Apex clearing engines for automated triggers",
                        color = TextMuted,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Simulated brokerage choices
                    val brokersList = listOf("Robinhood", "Fidelity", "E*TRADE", "Webull")
                    var currentOptionSelected by remember { mutableStateOf(brokerName) }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        brokersList.take(2).forEach { option ->
                            val active = currentOptionSelected == option
                            Button(
                                onClick = { currentOptionSelected = option },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (active) SecondaryAccent else SurfaceCard,
                                    contentColor = TextPrimary
                                ),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(option, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        brokersList.drop(2).forEach { option ->
                            val active = currentOptionSelected == option
                            Button(
                                onClick = { currentOptionSelected = option },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (active) SecondaryAccent else SurfaceCard,
                                    contentColor = TextPrimary
                                ),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(option, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    TextField(
                        value = mockBrokerAccountNoInput,
                        onValueChange = { mockBrokerAccountNoInput = it },
                        placeholder = { Text("Account Identifier (e.g. APEX-50A)", color = TextMuted, fontSize = 13.sp) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = SurfaceCard,
                            unfocusedContainerColor = SurfaceCard,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent
                        )
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TextButton(onClick = { showBrokerConnectionDialog = false }) {
                            Text("Dismiss", color = TextMuted)
                        }
                        
                        Button(
                            onClick = {
                                if (mockBrokerAccountNoInput.isNotBlank()) {
                                    viewModel.updateBrokerage(currentOptionSelected, mockBrokerAccountNoInput)
                                    showBrokerConnectionDialog = false
                                    mockBrokerAccountNoInput = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent)
                        ) {
                            Text("Secure Link", color = DarkBackground, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    // Risk profile selection dialog
    if (showRiskProfileDialog) {
        Dialog(onDismissRequest = { showRiskProfileDialog = false }) {
            Card(
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                border = BorderStroke(1.dp, BorderMuted),
                shape = RoundedCornerShape(24.dp)
            ) {
                Column(modifier = Modifier.padding(24.dp)) {
                    Text(
                        "Risk Tolerance Profile",
                        color = TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Alert algorithms and advisor recommendations customize automatically off your criteria",
                        color = TextMuted,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    val profiles = listOf("Conservative", "Moderate", "Aggressive")
                    profiles.forEach { profileType ->
                        val currentActive = profile?.riskTolerance == profileType
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (currentActive) PrimaryAccent.copy(alpha = 0.12f) else Color.Transparent)
                                .clickable {
                                    viewModel.updateRiskProfile(profileType)
                                    showRiskProfileDialog = false
                                }
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = currentActive,
                                onClick = {
                                    viewModel.updateRiskProfile(profileType)
                                    showRiskProfileDialog = false
                                },
                                colors = RadioButtonDefaults.colors(selectedColor = PrimaryAccent)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(profileType, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                val desc = when (profileType) {
                                    "Conservative" -> "Focuses on high margin dividends and low beta stability (JNJ, XOM)."
                                    "Aggressive" -> "Speculates on semiconductor indexes and high alpha electric sectors (NVDA, TSLA)."
                                    else -> "Balanced blending of mega-cap compounders, blue-chips and tech leaders."
                                }
                                Text(desc, color = TextMuted, fontSize = 11.sp)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    TextButton(
                        onClick = { showRiskProfileDialog = false },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Close", color = TextMuted)
                    }
                }
            }
        }
    }
}

@Composable
fun StockWatchlistItem(
    stock: StockModel,
    onClick: () -> Unit
) {
    val isPositive = stock.percentageChange >= 0
    val colorText = if (isPositive) PrimaryAccent else ExpenseAccent
    val sign = if (isPositive) "+" else ""

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag("stock_item_${stock.symbol}"),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        border = BorderStroke(1.dp, BorderMuted),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(modifier = Modifier.weight(1.5f)) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colorText.copy(alpha = 0.1f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stock.symbol,
                        color = colorText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        stock.symbol,
                        color = TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        stock.name,
                        color = TextMuted,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Miniature background pricing sparkline canvas
            StockLineChart(
                prices = stock.historicalPrices,
                modifier = Modifier
                    .weight(1.2f)
                    .height(30.dp)
                    .padding(horizontal = 8.dp),
                isPositive = isPositive
            )

            Column(
                horizontalAlignment = Alignment.End,
                modifier = Modifier.weight(1.3f)
            ) {
                Text(
                    text = "$${String.format("%.2f", stock.currentPrice)}",
                    color = TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = "$sign${stock.percentageChange}%",
                    color = colorText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun AlertLogItem(log: AlertLog) {
    Card(
        colors = CardDefaults.cardColors(containerColor = SurfaceCard.copy(alpha = 0.4f)),
        border = BorderStroke(1.dp, BorderMuted.copy(alpha = 0.5f)),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Filled.Notifications,
                contentDescription = "Alert notification bell trigger",
                tint = PrimaryAccent,
                modifier = Modifier
                    .size(20.dp)
                    .padding(top = 2.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    log.title,
                    color = TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    log.message,
                    color = TextMuted,
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
    }
}

// ==========================================
// STOCK DETAIL PANEL
// ==========================================

@Composable
fun StockDetailScreen(viewModel: InvestmentViewModel) {
    val stock by viewModel.selectedStock.collectAsStateWithLifecycle()
    val heldStocks by viewModel.holdings.collectAsStateWithLifecycle()
    val rules by viewModel.alertRules.collectAsStateWithLifecycle()
    val alertPriceInput by viewModel.alertTargetPriceInput.collectAsStateWithLifecycle()
    val alertTypeIsAbove by viewModel.alertTypeIsAbove.collectAsStateWithLifecycle()

    if (stock == null) return
    val currStock = stock!!
    val isPositive = currStock.percentageChange >= 0
    val colorAccent = if (isPositive) PrimaryAccent else ExpenseAccent
    val sign = if (isPositive) "+" else ""

    val userHolding = heldStocks.find { it.symbol == currStock.symbol }

    var buyQuantityInput by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            OptDetailHeader(title = currStock.name, onBack = { viewModel.navigateTo(Screen.DASHBOARD) })
        },
        containerColor = DarkBackground
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Live Prices Header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                currStock.symbol,
                                color = TextPrimary,
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Black
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                color = BorderMuted,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    currStock.sector,
                                    color = TextMuted,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(currStock.name, color = TextMuted, fontSize = 14.sp)
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            "$${String.format("%.2f", currStock.currentPrice)}",
                            color = TextPrimary,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            "$sign${currStock.percentageChange}% Change",
                            color = colorAccent,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // High-fidelity active line graph canvas
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = DarkSurface),
                    border = BorderStroke(1.dp, BorderMuted),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            "REAL-TIME TRANSACTION HISTORY GRAPH",
                            color = TextMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        StockLineChart(
                            prices = currStock.historicalPrices,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp),
                            isPositive = isPositive
                        )
                    }
                }
            }

            // Investment positions summary card (shows count if owned)
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = DarkSurface),
                    border = BorderStroke(1.dp, BorderMuted),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("YOUR INVESTMENT EXPOSURE", color = TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            if (userHolding != null) {
                                val totalValue = userHolding.shares * currStock.currentPrice
                                val holdingNet = totalValue - (userHolding.averagePrice * userHolding.shares)
                                val holdingSign = if (holdingNet >= 0) "+" else ""
                                val holdingColor = if (holdingNet >= 0) PrimaryAccent else ExpenseAccent
                                
                                Text(
                                    text = "${userHolding.shares.toInt()} Shares Owned",
                                    color = TextPrimary,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                                Text(
                                    text = "Avg Cost: $${String.format("%.2f", userHolding.averagePrice)} | Current Val: $${String.format("%.2f", totalValue)}",
                                    color = TextMuted,
                                    fontSize = 11.sp
                                )
                                Text(
                                    text = "Net: $holdingSign$${String.format("%.2f", holdingNet)}",
                                    color = holdingColor,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            } else {
                                Text(
                                    text = "Null positions. No shares owned.",
                                    color = TextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                        }

                        Icon(
                            imageVector = Icons.Filled.List,
                            contentDescription = "Holding badge asset",
                            tint = if (userHolding != null) PrimaryAccent else BorderMuted,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
            }

            // Stock Trading Order executions cards
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = DarkSurface),
                    border = BorderStroke(1.dp, BorderMuted),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            "LAUNCH PAPER TRADE INSTANTLY",
                            color = TextMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextField(
                                value = buyQuantityInput,
                                onValueChange = { buyQuantityInput = it },
                                placeholder = { Text("Shares (e.g. 10)", color = TextMuted, fontSize = 13.sp) },
                                modifier = Modifier
                                    .weight(1.5f)
                                    .testTag("trade_shares_input"),
                                shape = RoundedCornerShape(10.dp),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = SurfaceCard,
                                    unfocusedContainerColor = SurfaceCard,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary,
                                    focusedIndicatorColor = Color.Transparent,
                                    unfocusedIndicatorColor = Color.Transparent
                                )
                            )

                            Spacer(modifier = Modifier.width(12.dp))

                            Button(
                                onClick = {
                                    val qtyVal = buyQuantityInput.toDoubleOrNull()
                                    if (qtyVal != null && qtyVal > 0.0) {
                                        viewModel.executeOrder(qtyVal, isBuy = true)
                                        buyQuantityInput = ""
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .testTag("execute_buy_button")
                            ) {
                                Text("BUY", color = DarkBackground, fontWeight = FontWeight.Black, fontSize = 14.sp)
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            Button(
                                onClick = {
                                    val qtyVal = buyQuantityInput.toDoubleOrNull()
                                    if (qtyVal != null && qtyVal > 0.0) {
                                        viewModel.executeOrder(qtyVal, isBuy = false)
                                        buyQuantityInput = ""
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = ExpenseAccent),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .testTag("execute_sell_button")
                            ) {
                                Text("SELL", color = TextPrimary, fontWeight = FontWeight.Black, fontSize = 14.sp)
                            }
                        }
                    }
                }
            }

            // Custom Alarm Triggers setter
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = DarkSurface),
                    border = BorderStroke(1.dp, BorderMuted),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            "CREATE AUTOMATED TRADE TRIGGER STATUS",
                            color = TextMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )

                        Text(
                            "When the live ticking price hits your target, we automatically simulate a 10-share trade and fire an in-app push notification.",
                            color = TextMuted,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )

                        // Input field and direction selection
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextField(
                                value = alertPriceInput,
                                onValueChange = { viewModel.setAlertTargetPrice(it) },
                                placeholder = { Text("Target Price ($)", color = TextMuted, fontSize = 13.sp) },
                                modifier = Modifier
                                    .weight(1.5f)
                                    .testTag("trigger_price_input"),
                                shape = RoundedCornerShape(10.dp),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = SurfaceCard,
                                    unfocusedContainerColor = SurfaceCard,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary,
                                    focusedIndicatorColor = Color.Transparent,
                                    unfocusedIndicatorColor = Color.Transparent
                                )
                            )

                            Spacer(modifier = Modifier.width(12.dp))

                            // Radio Toggle Above / Below
                            Column(
                                modifier = Modifier.weight(1.1f),
                                horizontalAlignment = Alignment.Start
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.clickable { viewModel.setAlertTypeIsAbove(true) }
                                ) {
                                    RadioButton(
                                        selected = alertTypeIsAbove,
                                        onClick = { viewModel.setAlertTypeIsAbove(true) },
                                        colors = RadioButtonDefaults.colors(selectedColor = PrimaryAccent)
                                    )
                                    Text("Goes Above", color = TextPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.clickable { viewModel.setAlertTypeIsAbove(false) }
                                ) {
                                    RadioButton(
                                        selected = !alertTypeIsAbove,
                                        onClick = { viewModel.setAlertTypeIsAbove(false) },
                                        colors = RadioButtonDefaults.colors(selectedColor = PrimaryAccent)
                                    )
                                    Text("Goes Below", color = TextPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            IconButton(
                                onClick = { viewModel.saveAlertRule() },
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(PrimaryAccent)
                                    .testTag("save_trigger_btn")
                            ) {
                                Icon(Icons.Filled.Notifications, "Save Trigger", tint = DarkBackground)
                            }
                        }

                        // Listing active registered alert triggers of this stock symbol
                        val stockRules = rules.filter { it.symbol == currStock.symbol && !it.isTriggered }
                        if (stockRules.isNotEmpty()) {
                            Divider(color = BorderMuted, modifier = Modifier.padding(vertical = 12.dp))
                            Text("Pending Active Triggers:", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            stockRules.forEach { activeRule ->
                                val direct = if (activeRule.isAboveTrigger) "BUY/SELL when Price Rises Above" else "BUY/SELL when Price Drops Below"
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("$direct $${activeRule.targetPrice}", color = TextMuted, fontSize = 11.sp)
                                    }
                                    Icon(
                                        imageVector = Icons.Filled.Delete,
                                        contentDescription = "Remove Trigger rule",
                                        tint = ExpenseAccent,
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clickable { viewModel.removeAlertRule(activeRule.id) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Key Statistics Panel
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = DarkSurface),
                    border = BorderStroke(1.dp, BorderMuted),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            "KEY FINANCIAL SPECIFICATIONS",
                            color = TextMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("52W HIGH", color = TextMuted, fontSize = 10.sp)
                                Text("$${String.format("%.2f", currStock.highPrice)}", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(10.dp))
                                Text("VOLUME", color = TextMuted, fontSize = 10.sp)
                                Text(currStock.volume, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("52W LOW", color = TextMuted, fontSize = 10.sp)
                                Text("$${String.format("%.2f", currStock.lowPrice)}", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(10.dp))
                                Text("P/E RATIO", color = TextMuted, fontSize = 10.sp)
                                Text("${currStock.peRatio}", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("OPEN PRICE", color = TextMuted, fontSize = 10.sp)
                                Text("$${String.format("%.2f", currStock.openPrice)}", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(10.dp))
                                Text("DIV YIELD", color = TextMuted, fontSize = 10.sp)
                                Text("${currStock.dividendYield}%", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        Divider(color = BorderMuted, modifier = Modifier.padding(vertical = 14.dp))
                        
                        Text("COMPANY PROFILE", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text(
                            currStock.description,
                            color = TextPrimary,
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

// ==========================================
// GEMINI INVESTMENT ADVISORY SCREEN
// ==========================================

@Composable
fun AdvisorScreen(viewModel: InvestmentViewModel) {
    val adviceText by viewModel.advisorAdvice.collectAsStateWithLifecycle()
    val loading by viewModel.isLoadingAdvice.collectAsStateWithLifecycle()

    Scaffold(
        bottomBar = {
            BottomAppMenuBar(viewModel = viewModel, activeScreen = Screen.ADVISOR)
        },
        containerColor = DarkBackground
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        "GEMINI EXECUTIVE SUITE",
                        color = TextMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Text(
                        "Where to Invest & Why",
                        color = TextPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black
                    )
                }

                Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = "Gemini intelligence",
                    tint = PrimaryAccent,
                    modifier = Modifier.size(28.dp)
                )
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                border = BorderStroke(1.dp, BorderMuted),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    if (loading) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            CircularProgressIndicator(color = PrimaryAccent)
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                "Gemini is analyzing live stock tickers...",
                                color = TextMuted,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "Synthesizing customized portfolios...",
                                color = TextMuted,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    } else if (adviceText == null) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Info,
                                contentDescription = "Launch suggestion advice",
                                tint = PrimaryAccent.copy(alpha = 0.5f),
                                modifier = Modifier.size(56.dp)
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                "Generate Portfolio Report",
                                color = TextPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "Request real-time wealth advice evaluating your risk tolerance level and connected portfolio equity positions.",
                                color = TextMuted,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 6.dp)
                            )
                            Spacer(modifier = Modifier.height(20.dp))
                            Button(
                                onClick = { viewModel.fetchInvestmentAdvice() },
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Generate with Gemini", color = DarkBackground, fontWeight = FontWeight.Bold)
                            }
                        }
                    } else {
                        // Display beautiful markdown-support scroll text
                        LazyColumn(modifier = Modifier.fillMaxSize()) {
                            item {
                                Text(
                                    text = adviceText!!,
                                    color = TextPrimary,
                                    fontSize = 13.sp,
                                    lineHeight = 20.sp,
                                    modifier = Modifier.padding(bottom = 16.dp)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Button(
                                    onClick = { viewModel.fetchInvestmentAdvice() },
                                    colors = ButtonDefaults.buttonColors(containerColor = SecondaryAccent),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Re-Analyze Live Tickers", color = TextPrimary, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

// ==========================================
// 24/7 CUSTOMER SUPPORT CHAT INTERFACE
// ==========================================

@Composable
fun SupportChatScreen(viewModel: InvestmentViewModel) {
    val messages by viewModel.supportMessages.collectAsStateWithLifecycle()
    val chatInput by viewModel.chatInput.collectAsStateWithLifecycle()
    val sendingMsg by viewModel.isSendingChat.collectAsStateWithLifecycle()
    val scrollState = rememberLazyListState()

    // Keep chat scrolled down when messages land
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            scrollState.animateScrollToItem(messages.size - 1)
        }
    }

    Scaffold(
        bottomBar = {
            BottomAppMenuBar(viewModel = viewModel, activeScreen = Screen.SUPPORT)
        },
        containerColor = DarkBackground
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        "APEX SECURE SUPPORT",
                        color = TextMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Text(
                        "24/7 AI Customer Support",
                        color = TextPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black
                    )
                }

                IconButton(
                    onClick = { viewModel.clearChatMessages() }
                ) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = "Wipe history chat log",
                        tint = TextMuted
                    )
                }
            }

            // Quick suggestion chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val chips = listOf("How to set triggers?", "Tax Form report info?", "Integrated Brokerage?")
                chips.forEach { question ->
                    Surface(
                        modifier = Modifier
                            .clickable { viewModel.setChatInput(question) }
                            .padding(vertical = 2.dp),
                        color = SurfaceCard,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, BorderMuted)
                    ) {
                        Text(
                            text = question,
                            color = TextPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // Chat conversation history bubbles stream
            Card(
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                border = BorderStroke(1.dp, BorderMuted),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    LazyColumn(
                        state = scrollState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(messages) { msg ->
                            val isUser = msg.sender == "user"
                            ChatBubbleItem(msg.messageText, isUser)
                        }

                        if (sendingMsg) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    Surface(
                                        color = SurfaceCard,
                                        shape = RoundedCornerShape(topStart = 4.dp, topEnd = 16.dp, bottomEnd = 16.dp, bottomStart = 16.dp)
                                    ) {
                                        Text(
                                            "Typing support advice...",
                                            color = TextMuted,
                                            fontSize = 12.sp,
                                            fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Divider and Input Field
                    Divider(color = BorderMuted, modifier = Modifier.padding(vertical = 8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextField(
                            value = chatInput,
                            onValueChange = { viewModel.setChatInput(it) },
                            placeholder = { Text("Describe trade or trigger issues...", color = TextMuted, fontSize = 13.sp) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("support_chat_input"),
                            shape = RoundedCornerShape(10.dp),
                            maxLines = 3,
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = SurfaceCard,
                                unfocusedContainerColor = SurfaceCard,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent
                            )
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        IconButton(
                            onClick = { viewModel.sendChatMessage() },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(PrimaryAccent)
                                .testTag("support_send_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, "Send Chat Message", tint = DarkBackground)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
fun ChatBubbleItem(messageText: String, isUser: Boolean) {
    val alignment = if (isUser) Alignment.CenterEnd else Alignment.CenterStart
    val containerColor = if (isUser) SecondaryAccent else SurfaceCard
    val shape = if (isUser) {
        RoundedCornerShape(topStart = 16.dp, topEnd = 4.dp, bottomEnd = 16.dp, bottomStart = 16.dp)
    } else {
        RoundedCornerShape(topStart = 4.dp, topEnd = 16.dp, bottomEnd = 16.dp, bottomStart = 16.dp)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        contentAlignment = alignment
    ) {
        Surface(
            color = containerColor,
            shape = shape,
            border = BorderStroke(1.dp, BorderMuted.copy(alpha = 0.5f)),
            modifier = Modifier.widthIn(max = 280.dp)
        ) {
            Text(
                text = messageText,
                color = TextPrimary,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
            )
        }
    }
}

// ==========================================
// TAX EXPORT REPORT SCREEN
// ==========================================

@Composable
fun TaxReportScreen(viewModel: InvestmentViewModel) {
    val reportText by viewModel.taxReportText.collectAsStateWithLifecycle()
    val loading by viewModel.isGeneratingTaxReport.collectAsStateWithLifecycle()
    val clipboardManager = LocalClipboardManager.current

    Scaffold(
        bottomBar = {
            BottomAppMenuBar(viewModel = viewModel, activeScreen = Screen.TAX_REPORT)
        },
        containerColor = DarkBackground
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        "TAX RELEVANCY PORTAL",
                        color = TextMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Text(
                        "Export Capital Reports",
                        color = TextPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black
                    )
                }

                Icon(
                    imageVector = Icons.Filled.List,
                    contentDescription = "Tax sheet generation icon",
                    tint = SecondaryAccent,
                    modifier = Modifier.size(28.dp)
                )
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                border = BorderStroke(1.dp, BorderMuted),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    if (loading) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            CircularProgressIndicator(color = SecondaryAccent)
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                "Compiling ledger transactions...",
                                color = TextMuted,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "Calculating unrealized gains for IRS 8949...",
                                color = TextMuted,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(top = 4.dp)
                              )
                        }
                    } else if (reportText == null) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Info,
                                contentDescription = "Report analytics banner",
                                tint = SecondaryAccent.copy(alpha = 0.5f),
                                modifier = Modifier.size(56.dp)
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                "IRS Form 8949 Simulation",
                                color = TextPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "Generate a compliant capital-gains ledger report of your stock holdings. This summarizes cost basis, actual valuations, short-term earnings, and exports standard CSV files.",
                                color = TextMuted,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 6.dp)
                            )
                            Spacer(modifier = Modifier.height(20.dp))
                            Button(
                                onClick = { viewModel.generateTaxReport() },
                                colors = ButtonDefaults.buttonColors(containerColor = SecondaryAccent),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("generate_tax_record")
                            ) {
                                Text("Compile Tax Report", color = TextPrimary, fontWeight = FontWeight.Bold)
                            }
                        }
                    } else {
                        // Display generated CSV text content
                        Column(modifier = Modifier.fillMaxSize()) {
                            Text(
                                "COMPLED PREVIEW (CSV/FORM 8949):",
                                color = TextPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )

                            // Scrollable scroll container area holding CSV text
                            Surface(
                                color = DarkBackground,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, BorderMuted),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .padding(bottom = 12.dp)
                            ) {
                                LazyColumn(modifier = Modifier.padding(12.dp)) {
                                    item {
                                        Text(
                                            text = reportText!!,
                                            color = PrimaryAccent,
                                            fontSize = 11.sp,
                                            fontFamily = FontFamily.Monospace,
                                            lineHeight = 16.sp
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { viewModel.clearTaxReport() },
                                    colors = ButtonDefaults.buttonColors(containerColor = SurfaceCard),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Reset", color = TextPrimary, fontWeight = FontWeight.Bold)
                                }

                                Button(
                                    onClick = { 
                                        clipboardManager.setText(AnnotatedString(reportText!!))
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Copy Report Code", color = DarkBackground, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

// ==========================================
// ALERTS RULES LOGS MANAGER
// ==========================================

@Composable
fun AlertsManagerScreen(viewModel: InvestmentViewModel) {
    val rules by viewModel.alertRules.collectAsStateWithLifecycle()
    val availableStocks by viewModel.liveStocks.collectAsStateWithLifecycle()

    var showRuleAddDialog by remember { mutableStateOf(false) }
    var selectedStockSymbol by remember { mutableStateOf("AAPL") }
    var targetPriceValueInput by remember { mutableStateOf("") }
    var targetTypeAbove by remember { mutableStateOf(true) }

    Scaffold(
        bottomBar = {
            BottomAppMenuBar(viewModel = viewModel, activeScreen = Screen.AUTH) // Keeps highlight off default menus
        },
        topBar = {
            OptDetailHeader(title = "Trade Trigger Panel", onBack = { viewModel.navigateTo(Screen.DASHBOARD) })
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showRuleAddDialog = true },
                containerColor = PrimaryAccent,
                contentColor = DarkBackground,
                shape = CircleShape
            ) {
                Icon(Icons.Filled.Add, "Register new rule")
            }
        },
        containerColor = DarkBackground
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            Text(
                "Trigger limits automatically execute a simulated order of 10 shares the split second a live ticking price crosses your target criteria.",
                color = TextMuted,
                fontSize = 11.sp,
                modifier = Modifier.padding(vertical = 12.dp)
            )

            // Dynamic rule list
            val filteredRules = rules.filter { !it.isTriggered }
            if (filteredRules.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Notifications,
                        contentDescription = "Zero active trigger settings",
                        tint = BorderMuted,
                        modifier = Modifier.size(52.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("No Active Alert Rules Set", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text("Tap the floating action button to create customized trading boundaries.", color = TextMuted, fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp))
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredRules) { activeRule ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = DarkSurface),
                            border = BorderStroke(1.dp, BorderMuted),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(PrimaryAccent.copy(alpha = 0.15f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(activeRule.symbol, color = PrimaryAccent, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        val typePhrase = if (activeRule.isAboveTrigger) "Rises Above" else "Drops Below"
                                        Text(
                                            text = "${activeRule.symbol} Auto-Trade boundaries",
                                            color = TextPrimary,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Trigger when price $typePhrase $${activeRule.targetPrice}",
                                            color = TextMuted,
                                            fontSize = 11.sp
                                        )
                                    }
                                }

                                IconButton(
                                    onClick = { viewModel.removeAlertRule(activeRule.id) }
                                ) {
                                    Icon(Icons.Filled.Delete, "Cancel alarm trigger setting", tint = ExpenseAccent)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Add alarm trigger modal
    if (showRuleAddDialog) {
        Dialog(onDismissRequest = { showRuleAddDialog = false }) {
            Card(
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                border = BorderStroke(1.dp, BorderMuted),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "Set Custom Alert Trigger",
                        color = TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    // Simulated selection dropdown/row for available stocks
                    Text("Select Stock Ticker Target:", color = TextMuted, fontSize = 11.sp, modifier = Modifier.align(Alignment.Start))
                    Spacer(modifier = Modifier.height(6.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("AAPL", "GOOGL", "MSFT", "TSLA").forEach { sym ->
                            val active = selectedStockSymbol == sym
                            Button(
                                onClick = { selectedStockSymbol = sym },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (active) PrimaryAccent else SurfaceCard,
                                    contentColor = if (active) DarkBackground else TextPrimary
                                ),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(sym, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("NVDA", "AMZN", "JNJ", "XOM").forEach { sym ->
                            val active = selectedStockSymbol == sym
                            Button(
                                onClick = { selectedStockSymbol = sym },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (active) PrimaryAccent else SurfaceCard,
                                    contentColor = if (active) DarkBackground else TextPrimary
                                ),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(sym, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    TextField(
                        value = targetPriceValueInput,
                        onValueChange = { targetPriceValueInput = it },
                        placeholder = { Text("Target Threshold Price ($)", color = TextMuted, fontSize = 13.sp) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("rule_add_val_input"),
                        shape = RoundedCornerShape(10.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = SurfaceCard,
                            unfocusedContainerColor = SurfaceCard,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent
                        )
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { targetTypeAbove = true }
                        ) {
                            RadioButton(
                                selected = targetTypeAbove,
                                onClick = { targetTypeAbove = true },
                                colors = RadioButtonDefaults.colors(selectedColor = PrimaryAccent)
                            )
                            Text("Rises Above", color = TextPrimary, fontSize = 11.sp)
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { targetTypeAbove = false }
                        ) {
                            RadioButton(
                                selected = !targetTypeAbove,
                                onClick = { targetTypeAbove = false },
                                colors = RadioButtonDefaults.colors(selectedColor = PrimaryAccent)
                            )
                            Text("Drops Below", color = TextPrimary, fontSize = 11.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TextButton(onClick = { showRuleAddDialog = false }) {
                            Text("Discard", color = TextMuted)
                        }

                        Button(
                            onClick = {
                                val targetVal = targetPriceValueInput.toDoubleOrNull()
                                if (targetVal != null && targetVal > 0.0) {
                                    // Hacky pass back to viewModel state then trigger
                                    viewModel.selectStock(availableStocks.first { it.symbol == selectedStockSymbol })
                                    viewModel.setAlertTargetPrice(targetPriceValueInput)
                                    viewModel.setAlertTypeIsAbove(targetTypeAbove)
                                    viewModel.saveAlertRule()
                                    showRuleAddDialog = false
                                    targetPriceValueInput = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent)
                        ) {
                            Text("Active boundaries", color = DarkBackground, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// COMMON UI CORE BLOCKS
// ==========================================

@Composable
fun PushNotificationBanner(message: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.5.dp, PrimaryAccent),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("push_notification_banner_card")
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(PrimaryAccent.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Notifications,
                    contentDescription = "Notification alert indicator symbol",
                    tint = PrimaryAccent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    "Apex Trade trigger limit alert",
                    color = TextPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )
                Text(
                    message,
                    color = TextMuted,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun OptDetailHeader(
    title: String,
    onBack: () -> Unit
) {
    Surface(
        color = DarkBackground,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .height(56.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("back_button_arrow")) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Navigate backward screen",
                    tint = TextPrimary
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = title,
                color = TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun BottomAppMenuBar(
    viewModel: InvestmentViewModel,
    activeScreen: Screen
) {
    NavigationBar(
        containerColor = DarkSurface,
        tonalElevation = 0.dp,
        windowInsets = WindowInsets.navigationBars,
        modifier = Modifier.border(BorderStroke(1.dp, BorderMuted.copy(alpha = 0.5f)))
    ) {
        NavigationBarItem(
            selected = activeScreen == Screen.DASHBOARD,
            onClick = { viewModel.navigateTo(Screen.DASHBOARD) },
            icon = { Icon(Icons.Filled.Home, "Watchlist Dashboard") },
            label = { Text("Radar") },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = PrimaryAccent,
                unselectedIconColor = TextMuted,
                selectedTextColor = PrimaryAccent,
                unselectedTextColor = TextMuted,
                indicatorColor = PrimaryAccent.copy(alpha = 0.1f)
            )
        )

        NavigationBarItem(
            selected = activeScreen == Screen.ADVISOR,
            onClick = { viewModel.navigateTo(Screen.ADVISOR) },
            icon = { Icon(Icons.Filled.Star, "Executive AI Wealth advisor advice") },
            label = { Text("AI Advice") },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = PrimaryAccent,
                unselectedIconColor = TextMuted,
                selectedTextColor = PrimaryAccent,
                unselectedTextColor = TextMuted,
                indicatorColor = PrimaryAccent.copy(alpha = 0.1f)
            )
        )

        NavigationBarItem(
            selected = activeScreen == Screen.SUPPORT,
            onClick = { viewModel.navigateTo(Screen.SUPPORT) },
            icon = { Icon(Icons.Filled.Send, "24/7 financial support artificial chat assistance") },
            label = { Text("Help Chat") },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = PrimaryAccent,
                unselectedIconColor = TextMuted,
                selectedTextColor = PrimaryAccent,
                unselectedTextColor = TextMuted,
                indicatorColor = PrimaryAccent.copy(alpha = 0.1f)
            )
        )

        NavigationBarItem(
            selected = activeScreen == Screen.TAX_REPORT,
            onClick = { viewModel.navigateTo(Screen.TAX_REPORT) },
            icon = { Icon(Icons.Filled.List, "Ledger report export tax portal features") },
            label = { Text("Tax Form") },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = PrimaryAccent,
                unselectedIconColor = TextMuted,
                selectedTextColor = PrimaryAccent,
                unselectedTextColor = TextMuted,
                indicatorColor = PrimaryAccent.copy(alpha = 0.1f)
            )
        )
    }
}
