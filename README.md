# Personal AI Stock Trading Assistant (NSE / BSE)

> **A disciplined, quantitative decision-support copilot and personal trading assistant for the Indian stock market.**  
> Built with **Kotlin Multiplatform (KMP)**, **Jetpack Compose**, **React + TypeScript (Vite)**, **Ktor**, **LangGraph Multi-Agent AI**, and **PostgreSQL/H2**.  
> **Strictly for personal use. Capital preservation first. Zero LLM financial arithmetic.**

---

## 1. Project Overview & Philosophy

The **Personal AI Trading Assistant** is designed for retail investors and traders in Indian equities (NSE & BSE) with configurable capital scaling (default **₹1,00,000** paper capital or live **Dhan `/fundlimit`** balance). 

### Core Principles
1. **Strictly Personal Use:** Single-user self-directed system. No SaaS bloat, no subscription billing, no third-party data sharing.
2. **Capital Preservation First:** Never gambles on illiquid penny stocks. Strict mathematical cap of **1.0%–1.5% max risk per trade** (configurable in Risk Guardrails).
3. **The Deterministic Air-Gap:** All position sizing, statutory Indian taxes, stop-loss calculations, and order routing are written in **pure deterministic code**, never by LLM arithmetic.
4. **Risk Management Veto Authority:** Every trade proposal must pass through the Risk Engine. Any violation of capital limits, position concentration (> 30%), or risk/reward ratio (< 1:2) is **instantly vetoed**.
5. **Human-in-the-Loop:** All live orders require **explicit one-click manual authorization** on your mobile phone before execution.
6. **100% Free Data Feeds:** Utilizes zero-cost market data feeds (Dhan Developer API, NSE Official Bhavcopy, and Yahoo Finance historical cache) avoiding expensive monthly broker subscriptions like Zerodha's ₹4,000/month API fees.

---

## 2. Technology Stack

```
┌───────────────────────────────────┐ ┌───────────────────────────────────┐
│    Kotlin Multiplatform (KMP)     │ │    React + TypeScript Web App     │
│ • Android: Jetpack Compose        │ │ • Vite + Cyber-Fintech UI (`web/`)│
│ • iOS: SwiftUI Native Views       │ │ • Interactive Candle/Area Charts  │
│ • Shared Core: StateFlow & Ktor   │ │ • Portfolio, Backtest & AI Views  │
└─────────────────▲─────────────────┘ └─────────────────▲─────────────────┘
                  │     (HTTP / WSS · Local :8085 or Render HTTPS)       │
┌─────────────────▼─────────────────────────────────────▼─────────────────┐
│                      Kotlin + Ktor Backend Server                       │
│   • Ktor 3.0 (Netty Engine, ContentNegotiation, StatusPages, CORS)      │
│   • Exposed ORM + HikariCP Connection Pool                              │
│   • Database: Embedded H2 (Postgres-Mode) / PostgreSQL 16 & Redis 7     │
│   • Deterministic Risk Engine & Indian Statutory Taxes Matrix           │
│   • Virtual Paper Trading Broker & Live Broker Gateway Abstraction      │
└───────────────────────────────────▲─────────────────────────────────────┘
                                    │ (Internal REST Contracts)
┌───────────────────────────────────▼─────────────────────────────────────┐
│                  Python LangGraph Multi-Agent AI Service                │
│   • LangGraph StateGraph connecting 7 Specialized AI Agents             │
│   • Pydantic v2 Typed Schemas with Non-Negotiable Risk Veto             │
│   • Technical Indicators & Quantitative Screener Engines                │
└─────────────────────────────────────────────────────────────────────────┘
```

---

## 3. The 3 Supported Trading Strategies

### Strategy A: Long-Term Wealth Building
- **Fundamental Criteria:** ROCE > 15%, ROE > 13%, Debt-to-Equity < 1.0, steady YoY revenue and profit growth.
- **Valuation Filter:** P/E ratio between 10.0 and 40.0.
- **Holding Period:** Months to years.

### Strategy B: Swing Trading
- **Momentum Filter:** Price > 20 EMA > 50 EMA.
- **RSI Strength:** RSI (14) between 48.0 and 66.0 (momentum expansion zone).
- **Risk/Reward & Stop Loss:** ATR-based trailing stop loss placed 1.5× ATR below entry, target placed at 3.2× ATR above entry (**minimum 1:2.1 R:R**).
- **Holding Period:** Several days to a few weeks.

### Strategy C: Intraday Trading
- **Opening Range Breakout (ORB):** Price breaking above the first 15-minute high.
- **VWAP Confirmation:** Price sustained strictly above Volume-Weighted Average Price.
- **Execution & Safety:** Tight stop loss, maximum 1–2 trades per day, **strict mandatory 15:15 IST auto square-off**.

---

## 4. Multi-Agent AI Architecture

```mermaid
flowchart TD
    Start([Market Trigger: Scheduled / Real-time]) --> Agent1[1. Market Research Agent]
    Agent1 --> RegimeCheck{Is Market Tradable?}
    
    RegimeCheck -- "VIX > 24 (Extreme Panic)" --> Halt[Halt & Preserve Capital in Cash]
    RegimeCheck -- "Normal Regime" --> Agent2[2. Stock Screening Agent]
    
    Agent2 --> Agent3[3. Technical Analysis Agent]
    Agent2 --> Agent4[4. Fundamental Analysis Agent]
    
    Agent3 --> Agent5[5. News & Sentiment Agent]
    Agent4 --> Agent5
    
    Agent5 --> Agent6[6. Trading Signal Agent]
    Agent6 --> VetoCheck{"7. Risk Management Agent (VETO)"}
    
    VetoCheck -- "Violates 1.5% Risk, 30% Alloc, or 1:2 R:R" --> RejectedLog[Log Immutable Veto in Audit Trail]
    VetoCheck -- "Approved" --> PushMobile[Deliver Signal Card to Mobile Dashboard]
    
    PushMobile --> UserAction{"User Manual Review"}
    UserAction -- "Reject" --> UserLog[Log User Dismissal]
    UserAction -- "Approve & Execute" --> FinalRisk[Final Ktor Sizing & Broker Execution]
```

| Agent Name | Primary Responsibility | Deterministic Tooling |
| :--- | :--- | :--- |
| **1. Market Research Agent** | Monitors Nifty 50, Bank Nifty, Sensex, and India VIX | `fetch_indices()`, `eval_vix()` |
| **2. Stock Screening Agent** | Scans liquid NSE stocks (> ₹5 Cr daily turnover) | `screen_universe()`, `liquidity_filter()` |
| **3. Technical Analysis Agent** | Computes 20/50/200 EMA, RSI, MACD, Bollinger Bands, ATR | `TechnicalIndicators.kt` |
| **4. Fundamental Analysis Agent**| Evaluates balance sheets, ROCE, ROE, debt-to-equity | `balance_sheet_parser()` |
| **5. News & Sentiment Agent** | Analyzes corporate filings with timestamp validation | `fetch_nse_announcements()` |
| **6. Trading Signal Agent** | Formulates structured trade proposals (Entry, SL, Target) | `synthesize_signal()` |
| **7. Risk Management Agent** | **HARD VETO:** Validates position sizing, capital limits, R:R | `DeterministicRiskEngine.kt` |

---

## 5. Indian Statutory Taxes & Transaction Friction Matrix

All trade friction calculations use the exact statutory Indian rates for NSE Cash Equities:

| Cost Component | Delivery (CNC) | Intraday (MIS) |
| :--- | :--- | :--- |
| **Brokerage** | ₹0 (Dhan model) | Min(₹20, 0.05% of turnover) |
| **Securities Transaction Tax (STT)** | 0.1% on Buy side + 0.1% on Sell side | 0.025% on Sell side only |
| **Exchange Turnover Charges** | NSE: 0.00297% | NSE: 0.00297% |
| **GST** | 18% on (Brokerage + Exchange Charges + SEBI) | 18% on (Brokerage + Exchange Charges + SEBI) |
| **SEBI Turnover Charges** | ₹10 per crore (0.0001%) | ₹10 per crore (0.0001%) |
| **Stamp Duty** | 0.015% (Buy side only) | 0.003% (Buy side only) |

> **The 3x Friction Protection Rule:**  
> The Risk Engine calculates total round-trip charges (Entry + Target Exit). If expected gross reward is less than $3\times$ the round-trip friction, the trade is rejected.

---

## 6. Repository & Module Structure

```
personal_stock_analyzer/
├── backend/                               # Kotlin + Ktor Backend Server
│   ├── src/main/kotlin/com/personaltrade/backend/
│   │   ├── Application.kt                 # Bootstrapping & Koin DI
│   │   ├── intelligence/                  # Milestone 3: Technicals & Strategy Engines
│   │   │   ├── TechnicalIndicators.kt     # EMA, SMA, RSI, MACD, Bollinger Bands, ATR, VWAP
│   │   │   └── StrategyEngines.kt         # LongTerm, Swing, and Intraday screening logic
│   │   ├── ai/                            # Milestone 4: Grounded AI Copilot & Insights
│   │   │   └── AiAssistantService.kt      # Grounded natural-language query processor
│   │   ├── backtest/                      # Milestone 5: Historical Backtesting Engine
│   │   │   └── BacktestEngine.kt          # Walk-forward simulation with slippage & taxes
│   │   ├── broker/                        # Milestone 6: Broker Gateway Adapters
│   │   │   ├── BrokerGateway.kt           # Polymorphic broker interface
│   │   │   ├── PaperTradingBroker.kt      # Virtual in-memory paper trading matching engine
│   │   │   ├── DhanBrokerGateway.kt       # Dhan Developer API v2 integration
│   │   │   └── BrokerFactory.kt           # Dynamic gateway factory (PAPER / DHAN / LIVE)
│   │   ├── risk/                          # Deterministic Risk & Capital Math
│   │   │   ├── DeterministicRiskEngine.kt # Hard veto gatekeeper & position sizer
│   │   │   └── IndianStatutoryTaxes.kt    # Exact NSE fees, STT, GST, and Stamp Duty
│   │   ├── data/                          # Market data & candle provider
│   │   │   └── MarketDataProvider.kt      # Real quote generation & OHLCV candles
│   │   ├── db/                            # Exposed ORM Tables & Seed Data
│   │   │   ├── Tables.kt                  # Portfolios, Signals, Orders, Watchlists, Candles
│   │   │   └── DatabaseFactory.kt         # H2 / PostgreSQL HikariCP connection pool
│   │   ├── plugins/                       # Routing, Sockets, Serialization, StatusPages
│   │   └── routes/                        # REST endpoint controllers
│   │       ├── DashboardRoutes.kt
│   │       ├── SignalRoutes.kt
│   │       ├── OrderRoutes.kt
│   │       ├── PortfolioRoutes.kt
│   │       ├── RiskRoutes.kt
│   │       ├── WatchlistRoutes.kt
│   │       ├── StockRoutes.kt
│   │       ├── IntelligenceRoutes.kt
│   │       ├── AiRoutes.kt
│   │       └── BacktestRoutes.kt
│   └── src/main/resources/
│       ├── application.conf               # Config (Port 8085, DB, Risk thresholds)
│       └── logback.xml                    # Production logging configuration
│
├── mobile/                                # Kotlin Multiplatform Client
│   ├── shared/                            # KMP Shared Business Logic
│   │   └── src/commonMain/kotlin/com/personaltrade/shared/
│   │       ├── domain/SharedModels.kt     # Shared entities across Android & iOS
│   │       ├── data/ApiClient.kt          # Ktor client with multi-host auto-fallback
│   │       └── presentation/              # Shared ViewModels (StateFlow)
│   │           ├── DashboardViewModel.kt
│   │           ├── WatchlistViewModel.kt
│   │           ├── StockDetailsViewModel.kt
│   │           ├── AiChatViewModel.kt
│   │           └── BacktestViewModel.kt
│   ├── composeApp/                        # Android Jetpack Compose Application
│   │   └── src/main/kotlin/com/personaltrade/compose/
│   │       ├── MainActivity.kt            # 4-Tab Bottom Navigation Host
│   │       └── ui/
│   │           ├── theme/Theme.kt         # Financial Dark Palette
│   │           ├── components/
│   │           │   └── ChartComponent.kt  # Interactive Canvas Price & Volume Chart
│   │           └── screens/
│   │               ├── DashboardScreen.kt # Portfolio, Active Signals, Kill Switch
│   │               ├── WatchlistScreen.kt # Searchable Watchlist & Quick-Add Chips
│   │               ├── StockDetailsScreen.kt # Deep-dive Chart, Fundamentals & Technicals
│   │               ├── BacktestScreen.kt  # Interactive Strategy Simulation & Trade Log
│   │               └── AIChatScreen.kt    # Natural Language AI Copilot
│   └── iosApp/                            # iOS SwiftUI Application Shell
│       └── iosApp/ContentView.swift       # Native SwiftUI UI Binding
│
├── web/                                   # React + TypeScript + Vite Web App
│   ├── package.json
│   ├── vite.config.ts                     # Dev proxy (/api, /health -> :8085)
│   └── src/
│       ├── App.tsx                        # Responsive Sidebar & Tab Shell
│       ├── api/client.ts                  # API client (auto local/Render resolution)
│       ├── types/api.ts                   # Typed backend DTO contracts
│       ├── styles/theme.css               # Cyber-fintech dark design system
│       ├── utils/format.ts                # INR ₹ & Indian locale formatters
│       ├── components/                    # Reusable Charts & Dashboard Widgets
│       │   ├── AiRadarCard.tsx            # Pulsing signal radar & auto-scan countdown
│       │   ├── AssetAllocationDonut.tsx   # Portfolio cash vs equity donut chart
│       │   ├── InteractiveCandleChart.tsx # Candlestick/Area + Volume + Crosshair
│       │   ├── MarketSentimentGauge.tsx   # Fear/Greed gauge + India VIX badge
│       │   ├── MiniSparkline.tsx          # Inline SVG trend sparklines
│       │   ├── PortfolioChart.tsx         # Interactive area performance chart
│       │   └── StatCard.tsx               # Top KPI metric cards
│       └── views/                         # Primary Application Views
│           ├── DashboardView.tsx          # KPIs, Charts, Sentiment, Top Markets, Signals
│           ├── MarketsView.tsx            # Watchlist table, search & 35+ stock quick-add
│           ├── StockDetailView.tsx        # Equity terminal, ranges & fundamentals
│           ├── SignalsView.tsx            # Signal queue with status filters
│           ├── BacktestView.tsx           # Strategy simulator with capital tier selector
│           ├── AiCopilotView.tsx          # Grounded AI chat & Daily Market Regime
│           └── SettingsView.tsx           # Backend URL, API key, Capital & Risk guardrails
│
├── ai_service/                            # Python Multi-Agent Service (LangGraph)
│   ├── pyproject.toml
│   ├── requirements.txt
│   └── app/
│       ├── state.py                       # TypedDict AgentState
│       ├── main.py                        # FastAPI Gateway
│       ├── agents/                        # 7 Specialized Agents
│       └── graphs/trading_flow.py         # Compiled LangGraph Workflow
│
└── docker-compose.yml                     # PostgreSQL 16 & Redis 7 local services
```

---

## 7. How to Run the Application

### Prerequisites
- **Java 21:** (e.g. OpenJDK 21 via Homebrew: `brew install openjdk@21`)
- **Node.js 20+ & npm:** (for the React + Vite web frontend in `web/`)
- **Android Studio:** Ladybug / Meerkat or later with Android SDK 35
- **Python 3.11+** (for optional local LangGraph agent service)

---

### Step 1: Start the Backend Server

The backend runs on **Port 8085** (configured to avoid conflicts with Jenkins or local web servers on 8080).

**Via Terminal:**
```bash
./gradlew :backend:run
```

**Via Android Studio / IntelliJ:**
1. Open the project.
2. Locate `backend/src/main/kotlin/com/personaltrade/backend/Application.kt`.
3. Click the green **Run** arrow next to `fun main`.

---

### Step 2: Run the Mobile Application

1. Connect your Android phone via USB or start an Android Emulator.
2. In Android Studio, select the **`:mobile:composeApp`** run configuration.
3. Click **Run** (`Shift + F10`).

#### Device Connectivity:
- **On Physical Android Phone over Wi-Fi:** Ensure your phone is connected to the same Wi-Fi as your Mac. The app automatically connects to `http://192.168.0.249:8085`.
- **On Physical Android Phone over USB Cable:** Run:
  ```bash
  adb reverse tcp:8085 tcp:8085
  ```
  The app will instantly tunnel through the USB cable to `http://127.0.0.1:8085`.
- **On Android Emulator:** The app automatically connects to `http://10.0.2.2:8085`.

---

### Step 3: Run the Web Dashboard (`web/`)

1. Install dependencies and start the Vite development server:
   ```bash
   cd web
   npm install
   npm run dev
   ```
2. Open the local URL shown in the terminal (default **`http://localhost:5173/`**).
3. **Automatic Backend Connection:**
   - If your local backend is running on port `8085`, the web app connects to it via the Vite proxy.
   - If no local backend is running, it automatically falls back to your deployed **Render** backend (`https://personal-stock-analyzer.onrender.com`). You can also override the server URL or add an optional `X-API-KEY` header in the **Settings** tab.

#### Production Build & Static Hosting (Render Static Site / Vercel / Cloudflare Pages)
```bash
cd web
npm run build
```
- **Root Directory:** `web`
- **Build Command:** `npm install && npm run build`
- **Publish Directory:** `dist`
- **Optional Environment Variable:** `VITE_API_BASE_URL` (defaults to `https://personal-stock-analyzer.onrender.com`)

---

## 8. Client Screens & Features (Mobile & Web)

| View / Tab | Key Features |
| :--- | :--- |
| **1. Dashboard** | • **Top KPI Cards** (Total Portfolio, Available Cash, AI Signals, Open Positions) with inline sparklines.<br>• **Portfolio Performance** interactive area chart (`1H`, `1D`, `1W`, `1M`, `3M`, `1Y`), **Asset Allocation** donut chart, and **Market Sentiment** gauge.<br>• **Emergency Risk Guard / Kill Switch** toggle (instantly halts all order execution).<br>• Real-time Nifty 50, Bank Nifty, and Sensex index cards.<br>• **AI Signal Radar** scanner + active trade proposals with **"Approve & Execute"** and **"Reject"** actions.<br>• Open Positions with live unrealized P&L. |
| **2. Markets / Watchlist** | • Real-time search by symbol, company name, or sector.<br>• Quick-add chips from the 35+ NSE universe + direct custom symbol lookup on Web.<br>• Daily change badges, volume, sparkline trends, and one-tap removal.<br>• Clicking any stock opens its full **Stock Terminal / Details** view. |
| **3. Stock Details** | • Interactive Price Chart (Candlestick & Area modes on Web) with volume bars and hover/touch crosshair.<br>• Timeframe selectors: **`1D`**, **`1W`**, **`1M`**, **`1Y`**.<br>• Visual 52-Week Range and Day Range progress bars.<br>• Key Fundamentals (P/E, Market Cap, ROCE, ROE, Debt/Equity) and Technical Indicators (20 EMA, 50 EMA, RSI-14, MACD status). |
| **4. Backtest** | • Interactive historical simulation on any stock (RELIANCE, TCS, INFY, etc.).<br>• Select **Strategy** (`SWING`, `LONG_TERM`, `INTRADAY`), **Portfolio Capital** tier (`₹50k`–`₹10L`), and **Horizon**.<br>• Institutional Metrics: Final Equity, Net ROI %, Win Rate %, Profit Factor, Sharpe Ratio, Max Drawdown %, and Indian Tax/Brokerage breakdown.<br>• Complete trade ledger table showing entry, exit, outcome, and net returns. |
| **5. AI Copilot** | • Grounded natural-language assistant + Daily Market Regime sidebar (`VIX`, sector leadership, highlights).<br>• Ask queries like: *"Analyse Reliance Industries"*, *"Find stocks showing bullish momentum"*, *"What are the risks of trading TCS?"*.<br>• Cites verified market metrics, moving averages, balance sheets, and risk advisories. |
| **6. Settings (Web)** | • Switch between local backend and Render cloud URL, configure optional `X-API-KEY`.<br>• Update paper portfolio capital and validated Risk Engine guardrails (max risk %, max allocation %, min R:R, max positions). |

---

## 9. API Reference

All backend endpoints are accessible at `http://localhost:8085` (or `http://192.168.0.249:8085` on LAN):

| Endpoint | Method | Description |
| :--- | :--- | :--- |
| `/health` | `GET` | Health check & active broker status (`PaperTradingBroker` / `DhanBrokerGateway`). |
| `/api/v1/dashboard` | `GET` | Full dashboard summary (portfolio balance, indices, active signals, positions). |
| `/api/v1/signals` | `GET` | Retrieve all active and historical trade recommendations. |
| `/api/v1/signals/action`| `POST` | User 1-click authorization (`APPROVE` triggers risk validation & order placement; `REJECT` archives signal). |
| `/api/v1/orders` | `GET` / `POST` | Query active orders or submit new order with idempotency protection. |
| `/api/v1/portfolio` | `GET` | Query cash balance, allocated margin, realized and unrealized P&L. |
| `/api/v1/portfolio/capital` | `POST` | Update paper portfolio capital (`₹100` – `₹10,00,00,000` validated). |
| `/api/v1/risk/settings` | `GET` / `POST` | View or update validated risk rules (max risk %, capital ceiling, R:R, max positions). |
| `/api/v1/risk/kill-switch` | `POST` | Activate or deactivate the Emergency Kill Switch. |
| `/api/v1/watchlist` | `GET` / `POST` | View watched stocks or add a new stock to watchlist. |
| `/api/v1/watchlist/{symbol}` | `DELETE` | Remove a stock symbol from the watchlist. |
| `/api/v1/stocks/{symbol}` | `GET` | Comprehensive stock overview, fundamentals, and technical indicators. |
| `/api/v1/stocks/{symbol}/candles` | `GET` | Historical OHLCV candles (`?timeframe=1D|1W|1M|1Y`). |
| `/api/v1/intelligence/scan` | `GET` | Run multi-strategy scan (`LONG_TERM`, `SWING`, `INTRADAY`) across universe. |
| `/api/v1/intelligence/trigger-scan` | `POST` | Execute and persist a full 35+ stock universe scan into active signals. |
| `/api/v1/ai/chat` | `POST` | Natural-language AI copilot grounded in market data. |
| `/api/v1/ai/insights` | `GET` | Daily market regime summary, VIX commentary, and sector leadership. |
| `/api/v1/backtest/run` | `POST` | Execute walk-forward historical backtest with transaction friction and slippage. |
| `/ws/live` | `WebSocket` | Real-time tick broadcast and dashboard event streaming channel. |

---

## 10. Financial Safety Disclaimer

> [!CAUTION]
> This application is strictly an educational, decision-support, and quantitative research tool for personal use by the individual account owner. 
> 
> - Trading in financial markets involves substantial risk of loss.
> - Past performance and backtested simulations do not guarantee future results.
> - The application never guarantees profits and enforces capital preservation as its primary directive.
> - All live trading operations require explicit manual human review and confirmation.
