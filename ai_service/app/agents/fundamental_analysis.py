from typing import Dict, Any
from app.state import AgentState, FundamentalAnalysisResult

def fundamental_analysis_node(state: AgentState) -> Dict[str, Any]:
    """
    Agent 4: Fundamental Analysis Agent
    Evaluates ROCE, ROE, Debt/Equity, and YoY profit growth.
    """
    evaluations: Dict[str, FundamentalAnalysisResult] = {}

    for symbol in state.get("candidate_symbols", []):
        if symbol == "RELIANCE":
            evaluations[symbol] = FundamentalAnalysisResult(
                symbol="RELIANCE",
                pe_ratio=24.5,
                roce=16.8,
                roe=14.2,
                debt_to_equity=0.42,
                yoy_profit_growth=12.5,
                is_fundamentally_strong=True,
                summary="Manageable debt/equity (0.42), steady ROCE > 15%, solid cash flow generation."
            )

    return {"fundamental_evaluations": evaluations}
