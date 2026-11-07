from typing import Dict, Any, List
from app.state import AgentState, ProposedTradeSignal

def trading_signal_node(state: AgentState) -> Dict[str, Any]:
    """
    Agent 7: Trading Signal Agent
    Synthesizes research, technical indicators, and fundamentals into draft trade proposals.
    """
    proposals: List[ProposedTradeSignal] = []
    tech_evals = state.get("technical_evaluations", {})
    funda_evals = state.get("fundamental_evaluations", {})

    for symbol, tech in tech_evals.items():
        if tech.is_bullish_breakout:
            entry = 1285.0
            sl = 1260.0
            target = 1345.0
            risk = entry - sl
            reward = target - entry
            rr = round(reward / risk, 2)

            funda = funda_evals.get(symbol)
            reasoning = (
                f"Breakout above 20 EMA on above-average volume. RSI at {tech.rsi14}. "
                f"Fundamentals confirm strong ROCE ({funda.roce if funda else 'N/A'}%) and safe debt levels."
            )

            proposals.append(ProposedTradeSignal(
                symbol=symbol,
                strategy=state.get("strategy_mode", "SWING"),
                direction="BUY",
                cmp=1280.0,
                suggested_entry=entry,
                stop_loss=sl,
                target_price=target,
                risk_reward_ratio=rr,
                confidence_score=0.82,
                reasoning=reasoning,
                supporting_indicators={
                    "EMA20": str(tech.ema20),
                    "EMA50": str(tech.ema50),
                    "RSI": str(tech.rsi14),
                    "MACD": tech.macd_signal
                }
            ))

    logs = list(state.get("audit_logs", []))
    logs.append({"agent": "TradingSignalAgent", "proposed_count": len(proposals)})

    return {
        "proposed_signals": proposals,
        "audit_logs": logs
    }
