-- Initial Schema for Personal Stock Analyzer (NSE/BSE)

CREATE TABLE IF NOT EXISTS instruments (
    symbol VARCHAR(32) PRIMARY KEY,
    exchange VARCHAR(10) NOT NULL,
    company_name VARCHAR(128) NOT NULL,
    isin VARCHAR(32),
    sector VARCHAR(64),
    industry VARCHAR(64),
    tick_size DECIMAL(8, 2) DEFAULT 0.05,
    lot_size INT DEFAULT 1,
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS portfolios (
    id VARCHAR(64) PRIMARY KEY,
    mode VARCHAR(16) NOT NULL, -- 'PAPER' or 'LIVE'
    total_capital DECIMAL(15, 2) NOT NULL,
    cash_balance DECIMAL(15, 2) NOT NULL,
    allocated_margin DECIMAL(15, 2) DEFAULT 0.00,
    realized_pnl DECIMAL(15, 2) DEFAULT 0.00,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS user_risk_settings (
    id VARCHAR(64) PRIMARY KEY,
    portfolio_id VARCHAR(64) NOT NULL REFERENCES portfolios(id),
    total_capital DECIMAL(15, 2) NOT NULL,
    max_risk_per_trade_pct DECIMAL(5, 4) DEFAULT 0.015,
    max_daily_loss_pct DECIMAL(5, 4) DEFAULT 0.030,
    max_capital_per_trade_pct DECIMAL(5, 4) DEFAULT 0.300,
    min_risk_reward_ratio DECIMAL(5, 2) DEFAULT 2.00,
    max_open_positions INT DEFAULT 3,
    emergency_kill_switch BOOLEAN DEFAULT FALSE,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS trading_signals (
    id VARCHAR(64) PRIMARY KEY,
    symbol VARCHAR(32) NOT NULL REFERENCES instruments(symbol),
    strategy VARCHAR(32) NOT NULL, -- 'LONG_TERM', 'SWING', 'INTRADAY'
    direction VARCHAR(8) NOT NULL, -- 'BUY', 'SELL'
    cmp DECIMAL(12, 2) NOT NULL,
    suggested_entry DECIMAL(12, 2) NOT NULL,
    stop_loss DECIMAL(12, 2) NOT NULL,
    target_price DECIMAL(12, 2) NOT NULL,
    risk_reward_ratio DECIMAL(8, 2) NOT NULL,
    confidence_score DECIMAL(5, 4) NOT NULL,
    status VARCHAR(24) NOT NULL, -- 'ACTIVE', 'EXPIRED', 'APPROVED', 'REJECTED', 'EXECUTED'
    agent_reasoning TEXT,
    supporting_indicators TEXT,
    data_timestamp TIMESTAMP NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS orders (
    id VARCHAR(64) PRIMARY KEY,
    portfolio_id VARCHAR(64) NOT NULL REFERENCES portfolios(id),
    signal_id VARCHAR(64) REFERENCES trading_signals(id),
    idempotency_key VARCHAR(128) UNIQUE NOT NULL,
    broker_order_id VARCHAR(64),
    symbol VARCHAR(32) NOT NULL REFERENCES instruments(symbol),
    transaction_type VARCHAR(8) NOT NULL, -- 'BUY', 'SELL'
    product_type VARCHAR(16) NOT NULL,    -- 'CNC' (Delivery), 'MIS' (Intraday)
    order_type VARCHAR(16) NOT NULL,      -- 'MARKET', 'LIMIT', 'SL'
    quantity INT NOT NULL,
    price DECIMAL(12, 2) NOT NULL,
    trigger_price DECIMAL(12, 2) DEFAULT 0.00,
    status VARCHAR(24) NOT NULL,          -- 'PENDING_APPROVAL', 'SUBMITTED', 'FILLED', 'REJECTED', 'CANCELLED'
    filled_qty INT DEFAULT 0,
    avg_price DECIMAL(12, 2) DEFAULT 0.00,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS positions (
    id VARCHAR(64) PRIMARY KEY,
    portfolio_id VARCHAR(64) NOT NULL REFERENCES portfolios(id),
    symbol VARCHAR(32) NOT NULL REFERENCES instruments(symbol),
    strategy VARCHAR(32) NOT NULL,
    product_type VARCHAR(16) NOT NULL,
    quantity INT NOT NULL,
    avg_entry_price DECIMAL(12, 2) NOT NULL,
    current_price DECIMAL(12, 2) NOT NULL,
    stop_loss DECIMAL(12, 2),
    target_price DECIMAL(12, 2),
    unrealized_pnl DECIMAL(12, 2) DEFAULT 0.00,
    status VARCHAR(16) NOT NULL, -- 'OPEN', 'CLOSED'
    opened_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS trade_executions (
    id VARCHAR(64) PRIMARY KEY,
    order_id VARCHAR(64) NOT NULL REFERENCES orders(id),
    symbol VARCHAR(32) NOT NULL,
    quantity INT NOT NULL,
    execution_price DECIMAL(12, 2) NOT NULL,
    brokerage DECIMAL(10, 2) NOT NULL,
    stt DECIMAL(10, 2) NOT NULL,
    exchange_charges DECIMAL(10, 2) NOT NULL,
    gst DECIMAL(10, 2) NOT NULL,
    stamp_duty DECIMAL(10, 2) NOT NULL,
    total_charges DECIMAL(10, 2) NOT NULL,
    net_amount DECIMAL(15, 2) NOT NULL,
    executed_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS agent_audit_logs (
    id VARCHAR(64) PRIMARY KEY,
    run_id VARCHAR(64) NOT NULL,
    signal_id VARCHAR(64),
    agent_name VARCHAR(64) NOT NULL,
    inputs TEXT,
    outputs TEXT,
    risk_passed BOOLEAN NOT NULL,
    rejection_reason TEXT,
    latency_ms BIGINT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS watchlists (
    id VARCHAR(64) PRIMARY KEY,
    symbol VARCHAR(32) NOT NULL REFERENCES instruments(symbol),
    notes TEXT,
    added_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
