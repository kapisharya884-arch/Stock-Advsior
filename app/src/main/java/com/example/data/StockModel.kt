package com.example.data

import kotlin.random.Random

data class StockModel(
    val symbol: String,
    val name: String,
    val currentPrice: Double,
    val openPrice: Double,
    val highPrice: Double,
    val lowPrice: Double,
    val percentageChange: Double,
    val sector: String,
    val historicalPrices: List<Double>, // 10 points for drawing line charts
    val volume: String,
    val peRatio: Double,
    val dividendYield: Double,
    val description: String
)

object StockSimulator {
    private val descriptionMap = mapOf(
        "AAPL" to "Apple Inc. designs, manufactures, and markets smartphones, personal computers, tablets, wearables, and accessories worldwide. Its premium brand loyalty makes it a stellar core tech investment.",
        "GOOGL" to "Alphabet Inc. offers search, online advertising, cloud computing, and software services. It maintains a strong monopoly in AI integration, search engine analytics, and Android ecosystem systems.",
        "MSFT" to "Microsoft Corporation develops, licenses, and supports software, services, devices, and solutions. A leader in enterprise software, cloud structures (Azure), and major AI model sponsorships.",
        "TSLA" to "Tesla, Inc. designs, develops, manufactures, and leases fully electric vehicles, energy generation systems, and storage facilities. Known for its highly volatile trading spikes and aggressive retail interest.",
        "NVDA" to "NVIDIA Corporation designs graphics processing units (GPUs) for gaming and professional markets, as well as system on a chip units (SoCs) for mobile computing and automotive markets. The engine of modern AI chips.",
        "AMZN" to "Amazon.com, Inc. engages in the retail sale of consumer products and subscriptions globally. Powered by its industry-dominant cloud computing branch (AWS) and prime logistics network.",
        "JNJ" to "Johnson & Johnson researches, develops, and manufactures medical devices, pharmaceutical goods, and baby/health products. An excellent low-risk defensive stock choice for conservative accounts.",
        "XOM" to "Exxon Mobil Corp. engages in the exploration, production, and sale of crude oil and natural gas. Offers high-yield dividends and a natural hedge against global inflation spikes."
    )

    val initialStocks = listOf(
        StockModel("AAPL", "Apple Inc.", 182.30, 181.50, 183.50, 180.70, 0.44, "Tech", listOf(178.5, 179.2, 180.4, 178.9, 181.1, 180.5, 182.0, 181.3, 181.8, 182.3), "52.4M", 28.5, 0.52, descriptionMap["AAPL"]!!),
        StockModel("GOOGL", "Alphabet Inc.", 162.80, 161.40, 163.70, 160.90, 0.86, "Tech", listOf(158.2, 159.0, 160.5, 159.8, 161.2, 161.0, 162.1, 161.8, 162.4, 162.8), "23.1M", 24.2, 0.48, descriptionMap["GOOGL"]!!),
        StockModel("MSFT", "Microsoft Corp.", 415.50, 416.80, 418.90, 414.20, -0.31, "Tech", listOf(419.0, 418.5, 417.2, 416.0, 418.8, 415.4, 416.5, 414.9, 415.9, 415.5), "18.5M", 35.8, 0.72, descriptionMap["MSFT"]!!),
        StockModel("TSLA", "Tesla Inc.", 175.40, 178.90, 180.20, 173.80, -1.95, "Consumer", listOf(185.2, 182.4, 181.0, 179.5, 177.3, 179.1, 178.5, 176.4, 178.1, 175.4), "88.2M", 56.4, 0.00, descriptionMap["TSLA"]!!),
        StockModel("NVDA", "NVIDIA Corp.", 920.80, 908.40, 928.50, 902.10, 1.36, "Tech", listOf(885.0, 892.4, 901.0, 895.5, 912.4, 908.2, 915.0, 912.4, 918.5, 920.8), "44.9M", 72.1, 0.02, descriptionMap["NVDA"]!!),
        StockModel("AMZN", "Amazon.com Inc.", 185.30, 183.10, 186.20, 182.80, 1.20, "Consumer", listOf(180.1, 181.5, 182.4, 181.9, 183.0, 183.5, 184.8, 183.9, 184.5, 185.3), "31.2M", 41.5, 0.00, descriptionMap["AMZN"]!!),
        StockModel("JNJ", "Johnson & Johnson", 152.60, 153.10, 153.80, 151.90, -0.32, "Healthcare", listOf(154.5, 154.0, 153.2, 153.5, 152.9, 153.1, 152.8, 152.4, 152.9, 152.6), "8.1M", 15.2, 2.92, descriptionMap["JNJ"]!!),
        StockModel("XOM", "Exxon Mobil Corp.", 115.80, 115.20, 116.40, 114.80, 0.52, "Energy", listOf(113.2, 114.1, 114.5, 113.9, 115.0, 114.8, 115.2, 115.0, 115.5, 115.8), "14.2M", 12.8, 3.28, descriptionMap["XOM"]!!),
        StockModel("BENCH", "Global Stock Index", 100.0, 100.0, 101.0, 99.0, 0.0, "Finance", listOf(98.5, 99.1, 99.8, 99.3, 100.2, 100.0, 100.5, 100.3, 100.2, 100.0), "120.0M", 18.0, 1.80, "Global equity market representation.")
    )

    fun tick(stocks: List<StockModel>): List<StockModel> {
        return stocks.map { stock ->
            if (stock.symbol == "BENCH") return@map stock // Benchmark stays relatively flat
            
            // Volatility parameter per stock
            val vol = when (stock.symbol) {
                "TSLA" -> 0.02
                "NVDA" -> 0.015
                "AAPL", "GOOGL", "AMZN", "MSFT" -> 0.006
                else -> 0.004 // JNJ, XOM are stable
            }

            val priceChangePct = (Random.nextDouble() - 0.49) * vol // Tiny bias up
            val newPrice = stock.currentPrice * (1 + priceChangePct)
            val roundedPrice = Math.round(newPrice * 100.0) / 100.0
            
            val totalDiff = roundedPrice - stock.openPrice
            val newPct = Math.round((totalDiff / stock.openPrice * 100.0) * 100.0) / 100.0
            
            val newHigh = if (roundedPrice > stock.highPrice) roundedPrice else stock.highPrice
            val newLow = if (roundedPrice < stock.lowPrice) roundedPrice else stock.lowPrice
            
            // Shift historical values
            val newHistory = stock.historicalPrices.drop(1) + roundedPrice

            stock.copy(
                currentPrice = roundedPrice,
                percentageChange = newPct,
                highPrice = newHigh,
                lowPrice = newLow,
                historicalPrices = newHistory
            )
        }
    }
}
