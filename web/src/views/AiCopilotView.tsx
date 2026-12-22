import { useState } from 'react';
import { Bot, Send, ShieldCheck, Sparkles } from 'lucide-react';
import type { AiDailyInsight } from '../types/api';
import { api } from '../api/client';

interface ChatMessage {
  id: string;
  isUser: boolean;
  text: string;
  groundedStock?: string | null;
  riskWarning?: string;
  sources?: string[];
}

const SUGGESTED_PROMPTS = [
  'Analyse Reliance Industries',
  'Find stocks showing bullish momentum',
  'What is the current market sentiment?',
  'What are the risks of trading TCS?',
];

interface AiCopilotViewProps {
  insights: AiDailyInsight | null;
  onSelectStock: (symbol: string) => void;
}

export function AiCopilotView({ insights, onSelectStock }: AiCopilotViewProps) {
  const [messages, setMessages] = useState<ChatMessage[]>([
    {
      id: 'welcome',
      isUser: false,
      text: 'Hello! I am your Personal AI Trading Assistant grounded in live NSE fundamentals, EMA/RSI technicals, and deterministic capital protection rules. Ask me about any Indian stock.',
    },
  ]);
  const [input, setInput] = useState('');
  const [typing, setTyping] = useState(false);

  async function sendPrompt(text: string) {
    const trimmed = text.trim();
    if (!trimmed || typing) return;

    const userMsg: ChatMessage = {
      id: `u-${Date.now()}`,
      isUser: true,
      text: trimmed,
    };
    setMessages((prev) => [...prev, userMsg]);
    setInput('');
    setTyping(true);

    try {
      const res = await api.askAi(trimmed);
      setMessages((prev) => [
        ...prev,
        {
          id: `a-${Date.now()}`,
          isUser: false,
          text: res.reply,
          groundedStock: res.groundedStock,
          riskWarning: res.riskWarning,
          sources: res.sources,
        },
      ]);
    } catch (err) {
      setMessages((prev) => [
        ...prev,
        {
          id: `e-${Date.now()}`,
          isUser: false,
          text: `Could not reach AI service: ${err instanceof Error ? err.message : 'Unknown error'}`,
        },
      ]);
    } finally {
      setTyping(false);
    }
  }

  return (
    <div className="dashboard-bottom-grid" style={{ alignItems: 'start' }}>
      {/* Chat Panel */}
      <div
        className="cyber-card"
        style={{
          display: 'flex',
          flexDirection: 'column',
          height: 'calc(100vh - 150px)',
          minHeight: 520,
          padding: 0,
          overflow: 'hidden',
        }}
      >
        <div
          style={{
            padding: '14px 18px',
            borderBottom: '1px solid var(--border-subtle)',
            display: 'flex',
            alignItems: 'center',
            gap: 10,
          }}
        >
          <Bot size={18} color="#00f5a0" />
          <div>
            <div style={{ fontWeight: 700, fontSize: 14 }}>AI Trading Copilot</div>
            <div style={{ fontSize: 11, color: 'var(--text-secondary)' }}>
              Grounded in NSE EOD Feed, Balance Sheet Ratios & Risk Veto Rules
            </div>
          </div>
        </div>

        <div style={{ display: 'flex', flexWrap: 'wrap', gap: 6, padding: '10px 18px', borderBottom: '1px solid var(--border-subtle)' }}>
          {SUGGESTED_PROMPTS.map((p) => (
            <button
              key={p}
              type="button"
              className="btn-ghost"
              style={{ fontSize: 11, padding: '5px 10px' }}
              onClick={() => sendPrompt(p)}
            >
              <Sparkles size={11} color="#00f5a0" /> {p}
            </button>
          ))}
        </div>

        <div
          style={{
            flex: 1,
            overflowY: 'auto',
            padding: 18,
            display: 'flex',
            flexDirection: 'column',
            gap: 12,
          }}
        >
          {messages.map((m) => (
            <div
              key={m.id}
              style={{
                alignSelf: m.isUser ? 'flex-end' : 'flex-start',
                maxWidth: '82%',
                background: m.isUser ? '#00f5a0' : 'var(--bg-elevated)',
                color: m.isUser ? '#05080b' : '#ffffff',
                border: `1px solid ${m.isUser ? '#00f5a0' : 'var(--border-subtle)'}`,
                borderRadius: 14,
                padding: '12px 14px',
                fontSize: 13,
                lineHeight: 1.55,
                whiteSpace: 'pre-wrap',
              }}
            >
              {m.text}

              {m.riskWarning && (
                <div
                  style={{
                    marginTop: 8,
                    paddingTop: 8,
                    borderTop: '1px solid rgba(255,255,255,0.1)',
                    fontSize: 11,
                    color: '#fbbf24',
                    display: 'flex',
                    alignItems: 'center',
                    gap: 6,
                  }}
                >
                  <ShieldCheck size={13} /> {m.riskWarning}
                </div>
              )}

              {m.groundedStock && (
                <div style={{ marginTop: 8 }}>
                  <button
                    type="button"
                    className="btn-ghost"
                    style={{ fontSize: 11, padding: '4px 10px' }}
                    onClick={() => onSelectStock(m.groundedStock!)}
                  >
                    Open {m.groundedStock} Chart →
                  </button>
                </div>
              )}
            </div>
          ))}
          {typing && (
            <div style={{ fontSize: 12, color: 'var(--text-secondary)' }}>Analyzing market data...</div>
          )}
        </div>

        <form
          onSubmit={(e) => {
            e.preventDefault();
            sendPrompt(input);
          }}
          style={{
            padding: 12,
            borderTop: '1px solid var(--border-subtle)',
            display: 'flex',
            gap: 8,
          }}
        >
          <input
            className="cyber-input"
            placeholder="Ask about any NSE stock, EMA crossover, RSI, or risk sizing..."
            value={input}
            onChange={(e) => setInput(e.target.value)}
          />
          <button type="submit" className="btn-primary" disabled={typing || !input.trim()}>
            <Send size={14} /> Send
          </button>
        </form>
      </div>

      {/* Daily Market Brief Sidebar */}
      <div className="cyber-card" style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
        <div className="card-label">Daily Market Regime & Briefing</div>
        {insights ? (
          <>
            <div style={{ display: 'flex', flexWrap: 'wrap', gap: 8 }}>
              <span className="pill pill-green">{insights.marketRegime}</span>
              <span className="pill pill-cyan">VIX {insights.vixLevel.toFixed(2)}</span>
            </div>
            <div style={{ fontSize: 13, fontWeight: 600 }}>{insights.niftyTrend}</div>
            <div>
              <div style={{ fontSize: 11, color: 'var(--text-muted)', marginBottom: 6 }}>SECTOR LEADERSHIP</div>
              <div style={{ display: 'flex', flexWrap: 'wrap', gap: 6 }}>
                {insights.sectorLeadership.map((sec) => (
                  <span key={sec} className="pill pill-purple">{sec}</span>
                ))}
              </div>
            </div>
            <div>
              <div style={{ fontSize: 11, color: 'var(--text-muted)', marginBottom: 6 }}>KEY HIGHLIGHTS</div>
              <ul style={{ paddingLeft: 16, display: 'flex', flexDirection: 'column', gap: 6, fontSize: 12, color: 'var(--text-secondary)' }}>
                {insights.dailyKeyHighlights.map((h) => (
                  <li key={h}>{h}</li>
                ))}
              </ul>
            </div>
            <div
              style={{
                background: 'var(--neon-gold-dim)',
                border: '1px solid rgba(245,158,11,0.3)',
                borderRadius: 10,
                padding: 10,
                fontSize: 12,
                color: '#fbbf24',
              }}
            >
              {insights.riskAdvisory}
            </div>
          </>
        ) : (
          <div style={{ fontSize: 13, color: 'var(--text-secondary)' }}>Loading daily AI insights...</div>
        )}
      </div>
    </div>
  );
}
