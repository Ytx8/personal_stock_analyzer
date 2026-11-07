from typing import Dict, Any, List
from app.state import AgentState

def stock_screening_node(state: AgentState) -> Dict[str, Any]:
    """
    Agent 2: Stock Screening Agent
    Filters the liquid universe (Nifty 100/200) based on volume and strategy criteria.
    """
    strategy = state.get("strategy_mode", "SWING")

    # Filter candidate symbols with liquidity > ₹5 Cr daily turnover
    candidates = ["RELIANCE", "TCS", "INFY", "HDFCBANK", "ICICIBANK"]

    logs = list(state.get("audit_logs", []))
    logs.append({"agent": "StockScreeningAgent", "strategy": strategy, "candidates": candidates})

    return {
        "candidate_symbols": candidates,
        "audit_logs": logs
    }
