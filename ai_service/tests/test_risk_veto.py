import pytest
from app.state import AgentState, ProposedTradeSignal
from app.agents.risk_management import risk_management_node

def test_risk_management_vetoes_low_rr():
    state: AgentState = {
        "run_id": "test-1",
        "strategy_mode": "SWING",
        "market_regime": None,
        "candidate_symbols": ["TCS"],
        "technical_evaluations": {},
        "fundamental_evaluations": {},
        "news_evaluations": {},
        "proposed_signals": [
            ProposedTradeSignal(
                symbol="TCS",
                strategy="SWING",
                cmp=3000.0,
                suggested_entry=3000.0,
                stop_loss=2950.0,  # 50 risk
                target_price=3050.0, # 50 reward -> 1.0 R:R (< 2.0)
                risk_reward_ratio=1.0,
                confidence_score=0.75,
                reasoning="Test signal",
                supporting_indicators={}
            )
        ],
        "validated_signals": [],
        "rejected_signals": [],
        "audit_logs": []
    }

    result = risk_management_node(state)
    assert len(result["rejected_signals"]) == 1
    assert len(result["validated_signals"]) == 0
    assert "R:R ratio" in result["rejected_signals"][0].rejection_reason

def test_risk_management_approves_valid_trade():
    state: AgentState = {
        "run_id": "test-2",
        "strategy_mode": "SWING",
        "market_regime": None,
        "candidate_symbols": ["RELIANCE"],
        "technical_evaluations": {},
        "fundamental_evaluations": {},
        "news_evaluations": {},
        "proposed_signals": [
            ProposedTradeSignal(
                symbol="RELIANCE",
                strategy="SWING",
                cmp=1200.0,
                suggested_entry=1200.0,
                stop_loss=1170.0,  # 30 risk
                target_price=1275.0, # 75 reward -> 2.5 R:R
                risk_reward_ratio=2.5,
                confidence_score=0.85,
                reasoning="High conviction swing",
                supporting_indicators={}
            )
        ],
        "validated_signals": [],
        "rejected_signals": [],
        "audit_logs": []
    }

    result = risk_management_node(state)
    assert len(result["validated_signals"]) == 1
    assert len(result["rejected_signals"]) == 0
    val = result["validated_signals"][0]
    assert val.approved_quantity > 0
    assert val.allocated_capital <= 7500.0  # Under 30% capital allocation
    assert val.estimated_friction > 0.0
