package com.personaltrade.backend

import com.personaltrade.backend.data.MarketDataProvider
import com.personaltrade.backend.db.DatabaseFactory
import io.ktor.server.config.*
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class MarketDataProviderTest {

    @BeforeAll
    fun setup() {
        val config = MapApplicationConfig(
            "database.driver" to "org.h2.Driver",
            "database.url" to "jdbc:h2:mem:test_market_data;DB_CLOSE_DELAY=-1;MODE=PostgreSQL",
            "database.user" to "sa",
            "database.password" to ""
        )
        DatabaseFactory.init(config)
    }

    @Test
    fun `test getStockDetails returns valid fundamentals and technicals`() = runBlocking {
        val details = MarketDataProvider.getStockDetails("RELIANCE")
        assertNotNull(details)
        assertEquals("RELIANCE", details!!.symbol)
        assertTrue(details.cmp > 0.0)
        assertTrue(details.peRatio > 0.0)
        assertTrue(details.roce > 0.0)
        assertTrue(details.ema20 > 0.0)
        assertTrue(details.rsi14 in 0.0..100.0)
        assertTrue(details.yearHigh >= details.yearLow)
    }

    @Test
    fun `test getCandles returns valid OHLCV series for timeframe`() = runBlocking {
        val candles1M = MarketDataProvider.getCandles("TCS", "1M")
        assertFalse(candles1M.isEmpty())
        assertEquals(30, candles1M.size)

        candles1M.forEach { candle ->
            assertTrue(candle.high >= candle.low, "High must be >= Low")
            assertTrue(candle.open > 0.0)
            assertTrue(candle.close > 0.0)
            assertTrue(candle.volume > 0)
        }

        val candles1D = MarketDataProvider.getCandles("TCS", "1D")
        assertEquals(40, candles1D.size)
    }

    @Test
    fun `test getWatchlist returns pre-seeded stocks`() = runBlocking {
        val list = MarketDataProvider.getWatchlist()
        assertFalse(list.isEmpty(), "Watchlist should not be empty")
        val symbols = list.map { it.symbol }
        assertTrue(symbols.contains("RELIANCE"))
        assertTrue(symbols.contains("TCS"))
    }
}
