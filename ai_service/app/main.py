import uuid
from fastapi import FastAPI, HTTPException
from pydantic import BaseModel
from typing import Dict, Any, Optional

from app.graphs.trading_flow import build_trading_workflow
from app.state import AgentState

app = FastAPI(
    title="Personal AI Stock Trading Service (NSE/BSE)",
    version="1.0.0",
    description="Multi-Agent AI Orchestration with LangGraph and Deterministic Risk Controls"
)

graph = build_trading_workflow()

class DailyScanRequest(BaseModel):
    strategy_mode: str = "SWING" # "LONG_TERM", "SWING", "INTRADAY"

@app.get("/health")
def health():
    return {
        "status": "HEALTHY",
        "service": "ai-service",
        "market": "NSE/BSE"
    }

@app.post("/orchestration/run-daily-scan")
def run_daily_scan(request: DailyScanRequest):
    run_id = f"scan-{uuid.uuid4().hex[:8]}"

    initial_state: AgentState = {
        "run_id": run_id,
        "strategy_mode": request.strategy_mode,
        "market_regime": None,
        "candidate_symbols": [],
        "technical_evaluations": {},
        "fundamental_evaluations": {},
        "news_evaluations": {},
        "proposed_signals": [],
        "validated_signals": [],
        "rejected_signals": [],
        "audit_logs": []
    }

    try:
        final_state = graph.invoke(initial_state)
        return {
            "run_id": run_id,
            "strategy": request.strategy_mode,
            "validated_signals": final_state.get("validated_signals", []),
            "rejected_signals": final_state.get("rejected_signals", []),
            "market_regime": final_state.get("market_regime"),
            "audit_logs": final_state.get("audit_logs", [])
        }
    except Exception as e:
        raise HTTPException(status_code=500, detail=f"Graph orchestration error: {str(e)}")
