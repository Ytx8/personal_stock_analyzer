from langgraph.graph import StateGraph, END
from app.state import AgentState
from app.agents.market_research import market_research_node
from app.agents.stock_screening import stock_screening_node
from app.agents.technical_analysis import technical_analysis_node
from app.agents.fundamental_analysis import fundamental_analysis_node
from app.agents.news_sentiment import news_sentiment_node
from app.agents.trading_signal import trading_signal_node
from app.agents.risk_management import risk_management_node

def build_trading_workflow():
    workflow = StateGraph(AgentState)

    # 1. Register Nodes
    workflow.add_node("market_research", market_research_node)
    workflow.add_node("stock_screening", stock_screening_node)
    workflow.add_node("technical_analysis", technical_analysis_node)
    workflow.add_node("fundamental_analysis", fundamental_analysis_node)
    workflow.add_node("news_sentiment", news_sentiment_node)
    workflow.add_node("trading_signal", trading_signal_node)
    workflow.add_node("risk_management", risk_management_node)

    # 2. Define Execution Graph
    workflow.set_entry_point("market_research")
    workflow.add_edge("market_research", "stock_screening")
    workflow.add_edge("stock_screening", "technical_analysis")
    workflow.add_edge("technical_analysis", "fundamental_analysis")
    workflow.add_edge("fundamental_analysis", "news_sentiment")
    workflow.add_edge("news_sentiment", "trading_signal")
    workflow.add_edge("trading_signal", "risk_management")
    workflow.add_edge("risk_management", END)

    return workflow.compile()
