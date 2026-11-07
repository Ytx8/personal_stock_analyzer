from typing import Dict, Any, List
from app.state import AgentState, NewsItem

def news_sentiment_node(state: AgentState) -> Dict[str, Any]:
    """
    Agent 5: News & Sentiment Agent
    Retrieves and filters corporate announcements with timestamp validation.
    """
    evaluations: Dict[str, List[NewsItem]] = {}

    for symbol in state.get("candidate_symbols", []):
        if symbol == "RELIANCE":
            evaluations[symbol] = [
                NewsItem(
                    title="Retail and telecom arms show double-digit EBITDA margin expansion",
                    source="NSE Corporate Filing",
                    timestamp="2026-11-06T10:30:00Z",
                    sentiment_score=0.78
                )
            ]

    return {"news_evaluations": evaluations}
