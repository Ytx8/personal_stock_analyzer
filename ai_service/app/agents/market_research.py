from typing import Dict, Any
from app.state import AgentState, MarketRegime

def market_research_node(state: AgentState) -> Dict[str, Any]:
    """
    Agent 1: Market Research Agent
    Monitors indices (Nifty, BankNifty, Sensex), India VIX, and sector flows.
    """
    # Deterministic baseline with structured summary
    vix = 14.2
    regime = "MODERATELY_BULLISH" if vix < 18.0 else "HIGH_VOLATILITY"

    market_summary = MarketRegime(
        regime=regime,
        nifty_trend="UPTREND",
        vix_level=vix,
        market_sentiment_score=0.65,
        summary="Nifty 50 holding above 20-day moving average. India VIX is calm at 14.2, favoring swing and intraday momentum setups."
    )

    logs = list(state.get("audit_logs", []))
    logs.append({"agent": "MarketResearchAgent", "regime": regime, "vix": vix})

    return {
        "market_regime": market_summary,
        "audit_logs": logs
    }
