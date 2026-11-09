package com.personaltrade.backend.data

import com.personaltrade.backend.db.DatabaseFactory
import com.personaltrade.backend.db.InstrumentsTable
import com.personaltrade.backend.db.MarketCandlesTable
import com.personaltrade.backend.db.WatchlistsTable
import com.personaltrade.backend.domain.models.*
import org.jetbrains.exposed.sql.selectAll
import org.slf4j.LoggerFactory
import java.math.BigDecimal
import java.util.UUID
import kotlin.math.abs
import kotlin.math.sin

object MarketDataProvider {
    private val logger = LoggerFactory.getLogger(MarketDataProvider::class.java)

    // Base market values for key Indian equities across Nifty 50 and high-growth sectors
    private val baseStockProfiles = mapOf(
        "RELIANCE" to StockProfile("Reliance Industries Ltd", "Energy", "Oil & Gas Refining", 1285.00, 1310.00, 1272.00, 1608.00, 1150.00, 24.5, 1720000.0, 16.8, 14.2, 0.42, 1272.5, 1255.0, 56.4, "BULLISH_CROSSOVER"),
        "TCS" to StockProfile("Tata Consultancy Services Ltd", "IT", "IT Services", 4120.00, 4165.00, 4095.00, 4590.00, 3315.00, 29.8, 1490000.0, 58.2, 51.5, 0.05, 4080.0, 4010.0, 62.1, "CONSOLIDATING_BULLISH"),
        "INFY" to StockProfile("Infosys Ltd", "IT", "IT Services", 1845.00, 1868.00, 1832.00, 1991.00, 1358.00, 27.4, 765000.0, 41.6, 32.8, 0.08, 1825.0, 1795.0, 58.9, "MOMENTUM_BREAKOUT"),
        "HDFCBANK" to StockProfile("HDFC Bank Ltd", "Financial Services", "Private Bank", 1740.00, 1755.00, 1728.00, 1794.00, 1363.00, 18.9, 1320000.0, 16.2, 15.4, 0.88, 1715.0, 1690.0, 54.0, "ACCUMULATION"),
        "ICICIBANK" to StockProfile("ICICI Bank Ltd", "Financial Services", "Private Bank", 1265.00, 1278.00, 1255.00, 1330.00, 925.00, 17.5, 890000.0, 17.8, 17.2, 0.75, 1245.0, 1220.0, 61.2, "BULLISH_TREND"),
        "TATAMOTORS" to StockProfile("Tata Motors Ltd", "Automobile", "Commercial Vehicles", 815.00, 828.00, 804.00, 1179.00, 650.00, 11.2, 300000.0, 22.4, 19.8, 0.65, 802.0, 788.0, 52.8, "RANGE_BOUND"),
        "BHARTIARTL" to StockProfile("Bharti Airtel Ltd", "Telecommunication", "Telecom Services", 1620.00, 1635.00, 1610.00, 1712.00, 910.00, 54.0, 940000.0, 18.4, 22.1, 1.15, 1605.0, 1570.0, 58.5, "MOMENTUM_BREAKOUT"),
        "LT" to StockProfile("Larsen & Toubro Ltd", "Construction", "Engineering & Infra", 3620.00, 3660.00, 3590.00, 3919.00, 2950.00, 34.0, 498000.0, 16.5, 14.8, 0.85, 3585.0, 3530.0, 55.2, "BULLISH_CROSSOVER"),
        "SBIN" to StockProfile("State Bank of India", "Financial Services", "PSU Bank", 835.00, 844.00, 828.00, 912.00, 555.00, 10.8, 745000.0, 14.2, 18.5, 1.25, 825.0, 810.0, 56.4, "MOMENTUM_EXPANSION"),
        "BAJFINANCE" to StockProfile("Bajaj Finance Ltd", "Financial Services", "NBFC", 6850.00, 6920.00, 6790.00, 7850.00, 6160.00, 28.5, 422000.0, 17.5, 21.0, 3.40, 6780.0, 6690.0, 61.2, "BULLISH_TREND"),
        "TITAN" to StockProfile("Titan Company Ltd", "Consumer Goods", "Gems & Jewellery", 3420.00, 3465.00, 3390.00, 3886.00, 3055.00, 38.0, 304000.0, 28.4, 24.5, 0.45, 3380.0, 3320.0, 59.8, "BULLISH_CONTINUATION"),
        "SUNPHARMA" to StockProfile("Sun Pharmaceutical Industries", "Healthcare", "Pharmaceuticals", 1840.00, 1865.00, 1825.00, 1960.00, 1180.00, 35.5, 441000.0, 18.2, 15.6, 0.08, 1820.0, 1785.0, 57.6, "ACCUMULATION_BULLISH"),
        "TRENT" to StockProfile("Trent Ltd", "Consumer Services", "Retail", 6450.00, 6580.00, 6390.00, 8345.00, 2850.00, 95.0, 229000.0, 36.5, 32.1, 0.22, 6380.0, 6120.0, 62.4, "MOMENTUM_BREAKOUT"),
        "HAL" to StockProfile("Hindustan Aeronautics Ltd", "Capital Goods", "Aerospace & Defence", 4280.00, 4340.00, 4220.00, 5675.00, 2450.00, 36.8, 286000.0, 31.5, 26.2, 0.00, 4210.0, 4120.0, 58.1, "DEFENCE_SURGE_BULLISH"),
        "BEL" to StockProfile("Bharat Electronics Ltd", "Capital Goods", "Defence Electronics", 295.00, 302.00, 291.00, 340.00, 138.00, 38.2, 215000.0, 34.2, 27.5, 0.00, 290.0, 282.0, 60.5, "BULLISH_EXPANSION"),
        "NTPC" to StockProfile("NTPC Ltd", "Power", "Power Generation", 395.00, 402.00, 390.00, 448.00, 245.00, 15.2, 383000.0, 11.2, 12.8, 1.35, 391.0, 385.0, 52.4, "STEADY_DIVIDEND"),
        "POWERGRID" to StockProfile("Power Grid Corporation", "Power", "Power Transmission", 325.00, 331.00, 322.00, 366.00, 205.00, 17.8, 302000.0, 13.8, 18.5, 1.45, 322.0, 318.0, 51.5, "UTILITY_CONSOLIDATION"),
        "ONGC" to StockProfile("Oil & Natural Gas Corporation", "Energy", "Oil & Gas Exploration", 258.00, 264.00, 254.00, 344.00, 192.00, 7.2, 324000.0, 14.5, 13.8, 0.48, 255.0, 252.0, 50.8, "VALUE_ACCUMULATION"),
        "M&M" to StockProfile("Mahindra & Mahindra Ltd", "Automobile", "Auto & Farm Equipment", 2840.00, 2890.00, 2810.00, 3220.00, 1515.00, 24.5, 353000.0, 18.8, 17.2, 0.15, 2805.0, 2750.0, 61.4, "AUTO_MOMENTUM_BULLISH"),
        "COALINDIA" to StockProfile("Coal India Ltd", "Metals & Mining", "Coal", 425.00, 432.00, 420.00, 543.00, 325.00, 7.5, 261000.0, 56.4, 48.2, 0.08, 420.0, 415.0, 53.2, "HIGH_YIELD_ACCUMULATION"),
        "ASIANPAINT" to StockProfile("Asian Paints Ltd", "Consumer Goods", "Paints", 2480.00, 2515.00, 2460.00, 3350.00, 2360.00, 48.0, 238000.0, 29.5, 25.1, 0.12, 2450.0, 2490.0, 46.5, "REVERSAL_WATCH"),
        "ITC" to StockProfile("ITC Ltd", "FMCG", "Diversified FMCG", 468.00, 474.00, 465.00, 528.00, 399.00, 26.5, 585000.0, 37.8, 31.2, 0.01, 464.0, 458.0, 55.8, "FMCG_FORTRESS_BULLISH"),
        "AXISBANK" to StockProfile("Axis Bank Ltd", "Financial Services", "Private Bank", 1160.00, 1175.00, 1148.00, 1339.00, 975.00, 13.8, 358000.0, 15.8, 16.5, 0.82, 1145.0, 1130.0, 55.4, "BULLISH_CROSSOVER"),
        "KOTAKBANK" to StockProfile("Kotak Mahindra Bank", "Financial Services", "Private Bank", 1780.00, 1805.00, 1765.00, 1930.00, 1545.00, 19.5, 354000.0, 14.2, 13.8, 0.72, 1765.0, 1750.0, 54.0, "BASE_CONSOLIDATION"),
        "MARUTI" to StockProfile("Maruti Suzuki India Ltd", "Automobile", "Passenger Vehicles", 11450.00, 11620.00, 11380.0, 13680.00, 10050.00, 24.2, 360000.0, 19.5, 16.8, 0.02, 11320.0, 11150.0, 56.8, "QUALITY_COMPOUNDER"),
        "HCLTECH" to StockProfile("HCL Technologies Ltd", "IT", "IT Services", 1860.00, 1885.00, 1845.00, 1950.00, 1235.00, 26.8, 504000.0, 32.5, 26.4, 0.07, 1835.0, 1795.0, 59.2, "IT_DIVIDEND_GROWTH"),
        "ULTRACEMCO" to StockProfile("UltraTech Cement Ltd", "Construction Materials", "Cement", 11200.00, 11350.00, 11100.0, 12100.00, 8200.00, 38.0, 323000.0, 14.8, 12.5, 0.28, 11080.0, 10950.0, 54.5, "INFRA_GROWTH"),
        "WIPRO" to StockProfile("Wipro Ltd", "IT", "IT Services", 565.00, 574.00, 558.00, 585.00, 395.00, 22.8, 295000.0, 16.2, 14.5, 0.21, 558.0, 545.0, 57.0, "TECH_TURNAROUND"),
        "JSWSTEEL" to StockProfile("JSW Steel Ltd", "Metals & Mining", "Steel", 965.00, 978.00, 955.00, 1060.00, 750.00, 25.5, 236000.0, 13.5, 11.8, 1.15, 952.0, 940.0, 57.1, "METALS_MOMENTUM"),
        "NESTLEIND" to StockProfile("Nestle India Ltd", "FMCG", "Packaged Foods", 2320.00, 2350.00, 2305.00, 2775.00, 2150.00, 68.0, 223000.0, 125.0, 98.0, 0.12, 2305.0, 2340.0, 48.2, "BLUECHIP_ACCUMULATION"),
        "DIVISLAB" to StockProfile("Divi's Laboratories Ltd", "Healthcare", "Pharma API", 5850.00, 5940.00, 5790.00, 6350.00, 3420.00, 55.0, 155000.0, 18.5, 15.2, 0.01, 5780.0, 5650.0, 58.6, "PHARMA_API_LEADER"),
        "ZOMATO" to StockProfile("Zomato Ltd", "Consumer Services", "E-Commerce", 275.00, 284.00, 270.00, 304.00, 112.00, 88.0, 242000.0, 12.5, 9.8, 0.02, 268.0, 255.0, 63.8, "QUICK_COMMERCE_SURGE"),
        "VBL" to StockProfile("Varun Beverages Ltd", "FMCG", "Beverages", 630.00, 642.00, 622.00, 685.00, 420.00, 52.0, 205000.0, 27.5, 24.2, 0.45, 622.0, 605.0, 59.2, "FMCG_GROWTH_LEADER"),
        "JIOFIN" to StockProfile("Jio Financial Services", "Financial Services", "Fintech & Loans", 315.00, 322.00, 310.00, 395.00, 205.00, 110.0, 200000.0, 8.5, 7.2, 0.00, 310.0, 302.0, 54.8, "FINTECH_EXPANSION"),
        "BAJAJ-AUTO" to StockProfile("Bajaj Auto Ltd", "Automobile", "2-Wheelers", 9850.00, 9980.00, 9740.00, 12770.00, 5350.00, 31.0, 276000.0, 32.8, 28.5, 0.02, 9750.0, 9600.0, 57.5, "AUTO_COMPOUNDER")
    )

    data class StockProfile(
        val companyName: String,
        val sector: String,
        val industry: String,
        val cmp: Double,
        val dayHigh: Double,
        val dayLow: Double,
        val yearHigh: Double,
        val yearLow: Double,
        val peRatio: Double,
        val marketCapCr: Double,
        val roce: Double,
        val roe: Double,
        val debtToEquity: Double,
        val ema20: Double,
        val ema50: Double,
        val rsi14: Double,
        val macdStatus: String
    )

    fun getAllSupportedSymbols(): List<String> = baseStockProfiles.keys.toList()

    fun getStockProfile(symbol: String): StockProfile = baseStockProfiles[symbol.uppercase()] ?: generateDynamicProfile(symbol)

    private fun generateDynamicProfile(symbol: String): StockProfile {
        val sym = symbol.uppercase()
        val hash = kotlin.math.abs(sym.hashCode())
        val baseCmp = 150.0 + (hash % 3500)
        val dayLow = Math.round((baseCmp * 0.985) * 100.0) / 100.0
        val dayHigh = Math.round((baseCmp * 1.018) * 100.0) / 100.0
        val yrLow = Math.round((baseCmp * 0.68) * 100.0) / 100.0
        val yrHigh = Math.round((baseCmp * 1.38) * 100.0) / 100.0
        val pe = 12.0 + (hash % 35)
        val mcap = 15000.0 + (hash % 450000)
        val roce = 14.0 + (hash % 24)
        val roe = 12.0 + (hash % 20)
        val de = Math.round(((hash % 12) / 10.0) * 10.0) / 10.0
        val ema20 = Math.round((baseCmp * 0.99) * 100.0) / 100.0
        val ema50 = Math.round((baseCmp * 0.975) * 100.0) / 100.0
        val rsi = 46.0 + (hash % 22)

        return StockProfile(
            companyName = "$sym India Ltd",
            sector = "Diversified Equities",
            industry = "Indian Equities",
            cmp = baseCmp,
            dayHigh = dayHigh,
            dayLow = dayLow,
            yearHigh = yrHigh,
            yearLow = yrLow,
            peRatio = pe,
            marketCapCr = mcap,
            roce = roce,
            roe = roe,
            debtToEquity = de,
            ema20 = ema20,
            ema50 = ema50,
            rsi14 = rsi,
            macdStatus = if (rsi > 54.0) "BULLISH_MOMENTUM" else "CONSOLIDATING"
        )
    }

    suspend fun getStockDetails(symbol: String): StockDetails {
        val sym = symbol.uppercase()
        val profile = baseStockProfiles[sym] ?: generateDynamicProfile(sym)

        val isWatched = DatabaseFactory.dbQuery {
            WatchlistsTable.selectAll().where { WatchlistsTable.symbol eq sym }.count() > 0
        }

        val dayChange = profile.cmp - profile.dayLow
        val dayChangePct = (dayChange / profile.dayLow) * 100.0

        return StockDetails(
            symbol = sym,
            companyName = profile.companyName,
            exchange = "NSE",
            sector = profile.sector,
            industry = profile.industry,
            cmp = profile.cmp,
            change = Math.round(dayChange * 100.0) / 100.0,
            changePercent = Math.round(dayChangePct * 100.0) / 100.0,
            dayHigh = profile.dayHigh,
            dayLow = profile.dayLow,
            yearHigh = profile.yearHigh,
            yearLow = profile.yearLow,
            volume = 4850200L,
            avgVolume = 3920000L,
            peRatio = profile.peRatio,
            marketCapCr = profile.marketCapCr,
            roce = profile.roce,
            roe = profile.roe,
            debtToEquity = profile.debtToEquity,
            ema20 = profile.ema20,
            ema50 = profile.ema50,
            rsi14 = profile.rsi14,
            macdStatus = profile.macdStatus,
            summary = "${profile.companyName} is in ${profile.sector}. Current technicals indicate ${profile.macdStatus.lowercase().replace('_', ' ')} with RSI at ${profile.rsi14}.",
            isWatched = isWatched
        )
    }

    suspend fun getCandles(symbol: String, timeframe: String): List<Candle> {
        val sym = symbol.uppercase()
        val profile = baseStockProfiles[sym] ?: generateDynamicProfile(sym)

        val count = when (timeframe.uppercase()) {
            "1D" -> 40      // 40 5-min/15-min bars for intraday
            "1W" -> 35      // 35 bars
            "1M" -> 30      // 30 daily bars
            "1Y" -> 52      // 52 weekly bars
            else -> 30
        }

        val stepMillis = when (timeframe.uppercase()) {
            "1D" -> 15 * 60 * 1000L // 15 mins
            "1W" -> 4 * 3600 * 1000L
            "1M" -> 24 * 3600 * 1000L // 1 day
            "1Y" -> 7 * 24 * 3600 * 1000L // 1 week
            else -> 24 * 3600 * 1000L
        }

        val now = System.currentTimeMillis()
        val basePrice = profile.cmp
        val candles = mutableListOf<Candle>()

        for (i in (count - 1) downTo 0) {
            val time = now - (i * stepMillis)
            val wave = sin(i * 0.35) * (basePrice * 0.025)
            val open = Math.round((basePrice + wave + ((i % 3) * 1.5)) * 100.0) / 100.0
            val close = Math.round((open + (sin(i * 0.7) * (basePrice * 0.012))) * 100.0) / 100.0
            val high = Math.round((maxOf(open, close) + abs(sin(i * 1.1) * (basePrice * 0.008))) * 100.0) / 100.0
            val low = Math.round((minOf(open, close) - abs(sin(i * 0.9) * (basePrice * 0.008))) * 100.0) / 100.0
            val volume = 120000L + (abs(sin(i * 0.5)) * 450000L).toLong()

            candles.add(
                Candle(
                    timestamp = time,
                    open = open,
                    high = high,
                    low = low,
                    close = close,
                    volume = volume
                )
            )
        }

        return candles
    }

    suspend fun getWatchlist(): List<WatchlistItem> {
        return DatabaseFactory.dbQuery {
            val watched = WatchlistsTable.selectAll().toList()
            watched.mapNotNull { row ->
                val symbol = row[WatchlistsTable.symbol]
                val profile = baseStockProfiles[symbol]
                if (profile != null) {
                    val dayChange = profile.cmp - profile.dayLow
                    val dayChangePct = (dayChange / profile.dayLow) * 100.0
                    WatchlistItem(
                        id = row[WatchlistsTable.id],
                        symbol = symbol,
                        companyName = profile.companyName,
                        sector = profile.sector,
                        cmp = profile.cmp,
                        change = Math.round(dayChange * 100.0) / 100.0,
                        changePercent = Math.round(dayChangePct * 100.0) / 100.0,
                        dayHigh = profile.dayHigh,
                        dayLow = profile.dayLow,
                        volume = 3800000L,
                        addedAt = row[WatchlistsTable.addedAt]
                    )
                } else null
            }
        }
    }
}
