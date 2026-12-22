# Personal AI Stock Trading Assistant — Roadmap

> Confirmed project roadmap tracking completed `v1.0.0` capabilities and upcoming productionization phases.

---

## Completed Baseline (`v1.0.0`)

| Milestone | Scope | Key Modules |
| :--- | :--- | :--- |
| **Milestone 1–2: Core Platform, DB, Risk & Mobile Shell** | Ktor server (`:8085`), Exposed ORM (H2 Postgres-mode / PostgreSQL), deterministic risk veto engine (1.5% max risk, 30% max allocation, 1:2 R:R), NSE CNC/MIS statutory tax matrix, kill switch, KMP shared ViewModels, and Android Jetpack Compose 5-screen UI | `backend/.../Application.kt`, `backend/.../risk/`, `backend/.../db/`, `mobile/shared/`, `mobile/composeApp/` |
| **Milestone 3: Technicals & Strategy Engines** | Technical indicators (EMA, SMA, RSI, MACD, Bollinger Bands, ATR, VWAP) and Long-Term, Swing, & Intraday strategy scanning across the stock universe | `backend/.../intelligence/` |
| **Milestone 4: Grounded AI Copilot & Insights** | Deterministic natural-language query handler and daily market regime insights backed by `MarketDataProvider` and `StrategyEngines` | `backend/.../ai/` |
| **Milestone 5: Historical Backtesting Engine** | Walk-forward strategy simulation incorporating Indian statutory transaction charges and slippage | `backend/.../backtest/` |
| **Milestone 6: Broker Gateway Adapters & CI/Deploy** | Polymorphic `BrokerGateway`, `PaperTradingBroker`, `DhanBrokerGateway` (`/fundlimit` integration), Docker/Render deployment config, and GitHub Actions `:backend:test` CI | `backend/.../broker/`, `Dockerfile`, `render.yaml`, `.github/workflows/pr-check.yml` |

---

## Upcoming Phases

### Phase 1 (Milestone 7): Live Market Data Integration
**Goal:** Replace simulated market profiles and synthetic sine-wave candles with real zero-cost NSE/BSE market data.
- Replace hardcoded `baseStockProfiles` and `generateDynamicProfile()` in `MarketDataProvider.kt` with live quote and EOD ingestion (Dhan market data API, NSE Bhavcopy, and/or Yahoo Finance cache).
- Replace synthetic OHLCV generation in `MarketDataProvider.getCandles(...)` with persisted historical candles in `MarketCandlesTable`.
- Add scheduled market data refresh and rate-limit/cache handling.

### Phase 2 (Milestone 8): Full Live Broker Execution (Dhan v2)
**Goal:** Complete end-to-end live order management and portfolio synchronization in `DhanBrokerGateway.kt`.
- Implement live Dhan v2 HTTP calls for `submitOrder()`, `cancelOrder()`, `getPositions()`, `getOrders()`, and `getLiveQuote()`.
- Wire broker order status reconciliation, slippage/fill tracking, and persistent audit trails in PostgreSQL.
- Keep human-in-the-loop one-click mobile approval and the deterministic risk veto mandatory before any live order submission.

### Phase 3 (Milestone 9): Real LangGraph AI Orchestration & Backend Integration
**Goal:** Connect the Python `ai_service` multi-agent workflow to live data/LLMs and integrate it with the Kotlin backend.
- Replace baseline hardcoded node outputs in `ai_service/app/agents/` (e.g., `market_research.py`, `trading_signal.py`) with real market/news ingestion and LLM-powered synthesis while preserving the deterministic risk air-gap.
- Connect `backend/` (`AiAssistantService.kt` / `StrategyEngines.kt`) to `ai_service` (`/orchestration/run-daily-scan`) with graceful fallback when `ai_service` is offline.
- Add NSE corporate announcements / timestamp-validated news sentiment ingestion.

### Phase 4 (Milestone 10): Real-Time Streaming, Caching & Intraday Safety Automation
**Goal:** Upgrade `/ws/live`, activate Redis caching, and automate intraday risk guardrails.
- Upgrade `WebSocketRoutes.kt` (`/ws/live`) from polling a single `RELIANCE` quote every 3 seconds to multi-symbol live tick streaming and real-time signal/order status events.
- Wire `backend/` to the Redis 7 service (`docker-compose.yml`) for low-latency quote caching and pub/sub.
- Implement strict **15:15 IST Intraday (MIS) auto square-off** scheduler and automated daily loss-limit kill-switch triggers.

### Phase 5 (Milestone 11): iOS App Parity
**Goal:** Bring the SwiftUI iOS client up to feature parity with the Android Jetpack Compose app.
- Replace the static prototype in `mobile/iosApp/iosApp/ContentView.swift` with native SwiftUI views bound to the KMP `mobile/shared` ViewModels (`DashboardViewModel`, `WatchlistViewModel`, `StockDetailsViewModel`, `AiChatViewModel`, `BacktestViewModel`).
- Add interactive charts, signal approval actions, backtesting UI, and AI Copilot chat on iOS.
