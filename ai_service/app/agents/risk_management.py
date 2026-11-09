import math
from typing import Dict, Any, List
from app.state import AgentState, ProposedTradeSignal, ValidatedTradeSignal, RejectedTradeSignal

def calculate_indian_roundtrip_friction(entry: float, target: float, quantity: int, is_intraday: bool) -> float:
    turnover_entry = entry * quantity
    turnover_exit = target * quantity
    total_turnover = turnover_entry + turnover_exit

    # Brokerage (discount broker)
    brokerage = 0.0 if not is_intraday else min(20.0, turnover_entry * 0.0005) + min(20.0, turnover_exit * 0.0005)

    # STT
    if is_intraday:
        stt = turnover_exit * 0.00025 # 0.025% on sell side
    else:
        stt = total_turnover * 0.001   # 0.1% on buy & sell

    # Exchange Txn Charges (NSE 0.00297%)
    exchange_charges = total_turnover * 0.0000297

    # SEBI Charges (0.0001%)
    sebi_charges = total_turnover * 0.000001

    # Stamp Duty (Buy side only)
    stamp_duty = turnover_entry * (0.00003 if is_intraday else 0.00015)

    # GST (18% on Brokerage + Exchange + SEBI)
    gst = (brokerage + exchange_charges + sebi_charges) * 0.18

    total_friction = round(brokerage + stt + exchange_charges + sebi_charges + stamp_duty + gst, 2)
    return total_friction

def risk_management_node(state: AgentState) -> Dict[str, Any]:
    """
    Agent 6: Risk Management Agent (Deterministic VETO Authority)
    Validates trade proposals against hard mathematical boundaries.
    """
    total_capital = float(state.get("portfolio_capital", 100000.0))  # Dynamically sourced from active broker portfolio
    max_risk_pct = float(state.get("max_risk_pct", 0.015))           # Configurable risk per trade (default 1.5%)
    max_stock_alloc_pct = float(state.get("max_stock_alloc_pct", 0.30)) # Configurable allocation per stock (default 30%)
    min_rr_ratio = float(state.get("min_rr_ratio", 2.0))

    validated: List[ValidatedTradeSignal] = []
    rejected: List[RejectedTradeSignal] = []
    logs = list(state.get("audit_logs", []))

    for proposal in state.get("proposed_signals", []):
        risk_per_share = abs(proposal.suggested_entry - proposal.stop_loss)
        reward_per_share = abs(proposal.target_price - proposal.suggested_entry)

        # 1. Risk/Reward Check
        if risk_per_share <= 0:
            rejected.append(RejectedTradeSignal(proposal=proposal, rejection_reason="VETO: Zero risk distance between Entry and SL."))
            continue

        calculated_rr = round(reward_per_share / risk_per_share, 2)
        if calculated_rr < min_rr_ratio:
            rejected.append(RejectedTradeSignal(
                proposal=proposal,
                rejection_reason=f"VETO: R:R ratio ({calculated_rr}) is below the required minimum of {min_rr_ratio}."
            ))
            continue

        # 2. Position Sizing
        max_risk_allowed = total_capital * max_risk_pct
        quantity = math.floor(max_risk_allowed / risk_per_share)

        if quantity < 1:
            rejected.append(RejectedTradeSignal(
                proposal=proposal,
                rejection_reason=f"VETO: Risk per share (₹{risk_per_share}) exceeds maximum allowable trade loss (₹{max_risk_allowed})."
            ))
            continue

        # 3. Capital Ceiling (30%)
        max_capital_allowed = total_capital * max_stock_alloc_pct
        if (quantity * proposal.suggested_entry) > max_capital_allowed:
            quantity = math.floor(max_capital_allowed / proposal.suggested_entry)

        if quantity < 1:
            rejected.append(RejectedTradeSignal(
                proposal=proposal,
                rejection_reason="VETO: Cannot purchase 1 share within the 30% capital allocation ceiling."
            ))
            continue

        # 4. Indian Statutory Friction Evaluation
        is_intraday = (proposal.strategy == "INTRADAY")
        estimated_friction = calculate_indian_roundtrip_friction(
            proposal.suggested_entry, proposal.target_price, quantity, is_intraday
        )
        expected_gross_reward = reward_per_share * quantity
        net_reward = expected_gross_reward - estimated_friction

        # Expected reward must be >= 3x friction
        if net_reward < (3.0 * estimated_friction):
            rejected.append(RejectedTradeSignal(
                proposal=proposal,
                rejection_reason=f"VETO: High transaction friction. Roundtrip charges (₹{estimated_friction}) eat too large a portion of gross reward (₹{expected_gross_reward})."
            ))
            continue

        # Trade Approved
        validated.append(ValidatedTradeSignal(
            proposal=proposal,
            approved_quantity=quantity,
            allocated_capital=round(quantity * proposal.suggested_entry, 2),
            max_risk_amount=round(quantity * risk_per_share, 2),
            estimated_friction=estimated_friction,
            net_reward_amount=round(net_reward, 2)
        ))

        logs.append({
            "agent": "RiskManagementAgent",
            "decision": "APPROVED",
            "symbol": proposal.symbol,
            "quantity": quantity,
            "allocated_capital": round(quantity * proposal.suggested_entry, 2)
        })

    return {
        "validated_signals": validated,
        "rejected_signals": rejected,
        "audit_logs": logs
    }
