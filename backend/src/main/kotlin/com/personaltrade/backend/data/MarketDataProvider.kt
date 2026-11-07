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

    // Base market values for key Indian equities
    private val baseStockProfiles = mapOf(
        "RELIANCE" to StockProfile("Reliance Industries Ltd", "Energy", "Oil & Gas", 1285.00, 1310.00, 1272.00, 1608.00, 1150.00, 24.5, 1720000.0, 16.8, 14.2, 0.42, 1272.5, 1255.0, 56.4, "BULLISH_CROSSOVER"),
        "TCS" to StockProfile("Tata Consultancy Services", "IT", "IT Services", 4120.00, 4165.00, 4095.00, 4590.00, 3315.00, 29.8, 1490000.0, 58.2, 51.5, 0.05, 4080.0, 4010.0, 62.1, "CONSOLIDATING_BULLISH"),
        "INFY" to StockProfile("Infosys Ltd", "IT", "IT Services", 1845.00, 1868.00, 1832.00, 1991.00, 1358.00, 27.4, 765000.0, 41.6, 32.8, 0.08, 1825.0, 1795.0, 58.9, "MOMENTUM_BREAKOUT"),
        "HDFCBANK" to StockProfile("HDFC Bank Ltd", "Financial Services", "Private Bank", 1740.00, 1755.00, 1728.00, 1794.00, 1363.00, 18.9, 1320000.0, 16.2, 15.4, 0.88, 1715.0, 1690.0, 54.0, "ACCUMULATION"),
        "ICICIBANK" to StockProfile("ICICI Bank Ltd", "Financial Services", "Private Bank", 1265.00, 1278.00, 1255.00, 1330.00, 925.00, 17.5, 890000.0, 17.8, 17.2, 0.75, 1245.0, 1220.0, 61.2, "BULLISH_TREND"),
        "TATAMOTORS" to StockProfile("Tata Motors Ltd", "Automobile", "Commercial Vehicles", 815.00, 828.00, 804.00, 1179.00, 650.00, 11.2, 300000.0, 22.4, 19.8, 0.65, 802.0, 788.0, 52.8, "RANGE_BOUND")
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

    suspend fun getStockDetails(symbol: String): StockDetails? {
        val sym = symbol.uppercase()
        val profile = baseStockProfiles[sym] ?: return null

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
        val profile = baseStockProfiles[sym] ?: baseStockProfiles["RELIANCE"]!!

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
