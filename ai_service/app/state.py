from typing import TypedDict, List, Dict, Any, Optional
from pydantic import BaseModel, Field

class MarketRegime(BaseModel):
    regime: str = Field(description="BULLISH, BEARISH, RANGE_BOUND, HIGH_VOLATILITY")
    nifty_trend: str
    vix_level: float
    market_sentiment_score: float = Field(ge=-1.0, le=1.0)
    summary: str

class TechnicalAnalysisResult(BaseModel):
    symbol: str
    ema20: float
    ema50: float
    rsi14: float
    macd_signal: str
    bollinger_state: str
    vwap: Optional[float] = None
    support_level: float
    resistance_level: float
    is_bullish_breakout: bool

class FundamentalAnalysisResult(BaseModel):
    symbol: str
    pe_ratio: float
    roce: float
    roe: float
    debt_to_equity: float
    yoy_profit_growth: float
    is_fundamentally_strong: bool
    summary: str

class NewsItem(BaseModel):
    title: str
    source: str
    timestamp: str
    sentiment_score: float

class ProposedTradeSignal(BaseModel):
    symbol: str
    strategy: str # LONG_TERM, SWING, INTRADAY
    direction: str = "BUY"
    cmp: float
    suggested_entry: float
    stop_loss: float
    target_price: float
    risk_reward_ratio: float
    confidence_score: float
    reasoning: str
    supporting_indicators: Dict[str, str]

class ValidatedTradeSignal(BaseModel):
    proposal: ProposedTradeSignal
    approved_quantity: int
    allocated_capital: float
    max_risk_amount: float
    estimated_friction: float
    net_reward_amount: float

class RejectedTradeSignal(BaseModel):
    proposal: ProposedTradeSignal
    rejection_reason: str

class AgentState(TypedDict):
    run_id: str
    strategy_mode: str
    market_regime: Optional[MarketRegime]
    candidate_symbols: List[str]
    technical_evaluations: Dict[str, TechnicalAnalysisResult]
    fundamental_evaluations: Dict[str, FundamentalAnalysisResult]
    news_evaluations: Dict[str, List[NewsItem]]
    proposed_signals: List[ProposedTradeSignal]
    validated_signals: List[ValidatedTradeSignal]
    rejected_signals: List[RejectedTradeSignal]
    audit_logs: List[Dict[str, Any]]
