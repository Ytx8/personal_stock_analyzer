import { useState } from 'react';
import { CheckCircle2, RefreshCw, XCircle } from 'lucide-react';
import type { TradingSignal } from '../types/api';
import { formatInr, formatShortDate } from '../utils/format';

interface SignalsViewProps {
  signals: TradingSignal[];
  scanning: boolean;
  onScanMarket: () => void;
  onApprove: (id: string) => void;
  onReject: (id: string) => void;
  onSelectStock: (symbol: string) => void;
}

export function SignalsView({
  signals,
  scanning,
  onScanMarket,
  onApprove,
  onReject,
  onSelectStock,
}: SignalsViewProps) {
  const [statusFilter, setStatusFilter] = useState<'ALL' | 'ACTIVE' | 'EXECUTED' | 'REJECTED'>('ACTIVE');

  const filtered = signals.filter((s) => (statusFilter === 'ALL' ? true : s.status === statusFilter));

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
      <div
        className="cyber-card"
        style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 12 }}
      >
        <div className="tf-group">
          {(['ACTIVE', 'EXECUTED', 'REJECTED', 'ALL'] as const).map((status) => (
            <button
              key={status}
              type="button"
              onClick={() => setStatusFilter(status)}
              className={`tf-btn ${statusFilter === status ? 'active' : ''}`}
            >
              {status}
            </button>
          ))}
        </div>

        <button type="button" className="btn-primary" disabled={scanning} onClick={onScanMarket}>
          <RefreshCw size={14} />
          {scanning ? 'Scanning 35+ NSE Stocks...' : 'Run Universe Scan'}
        </button>
      </div>

      {filtered.length === 0 ? (
        <div className="cyber-card" style={{ padding: 36, textAlign: 'center', color: 'var(--text-secondary)' }}>
          No signals in status <strong>{statusFilter}</strong>. Trigger a universe scan to discover qualified setups.
        </div>
      ) : (
        <div
          style={{
            display: 'grid',
            gridTemplateColumns: 'repeat(auto-fill, minmax(340px, 1fr))',
            gap: 14,
          }}
        >
          {filtered.map((sig) => (
            <div
              key={sig.id}
              className="cyber-card interactive"
              style={{ display: 'flex', flexDirection: 'column', gap: 12 }}
            >
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                <div
                  onClick={() => onSelectStock(sig.symbol)}
                  style={{ display: 'flex', alignItems: 'center', gap: 8, cursor: 'pointer' }}
                >
                  <span style={{ fontSize: 17, fontWeight: 800 }}>{sig.symbol}</span>
                  <span className="pill pill-cyan">{sig.strategy}</span>
                </div>
                <div style={{ display: 'flex', gap: 6 }}>
                  <span className="pill pill-purple">{Math.round(sig.confidenceScore * 100)}% CONF</span>
                  <span className="pill pill-green">R:R 1:{sig.riskRewardRatio.toFixed(1)}</span>
                </div>
              </div>

              <div style={{ display: 'grid', gridTemplateColumns: 'repeat(4, 1fr)', gap: 8 }}>
                <div>
                  <div style={{ fontSize: 10, color: 'var(--text-muted)' }}>CMP</div>
                  <div className="mono" style={{ fontWeight: 700, fontSize: 12 }}>{formatInr(sig.cmp)}</div>
                </div>
                <div>
                  <div style={{ fontSize: 10, color: 'var(--text-muted)' }}>ENTRY</div>
                  <div className="mono" style={{ fontWeight: 700, fontSize: 12 }}>{formatInr(sig.suggestedEntry)}</div>
                </div>
                <div>
                  <div style={{ fontSize: 10, color: 'var(--text-muted)' }}>STOP LOSS</div>
                  <div className="mono" style={{ fontWeight: 700, fontSize: 12, color: 'var(--neon-red)' }}>
                    {formatInr(sig.stopLoss)}
                  </div>
                </div>
                <div>
                  <div style={{ fontSize: 10, color: 'var(--text-muted)' }}>TARGET</div>
                  <div className="mono" style={{ fontWeight: 700, fontSize: 12, color: 'var(--neon-teal)' }}>
                    {formatInr(sig.targetPrice)}
                  </div>
                </div>
              </div>

              <p style={{ fontSize: 12, color: 'var(--text-secondary)', lineHeight: 1.5 }}>
                {sig.agentReasoning}
              </p>

              <div
                style={{
                  display: 'flex',
                  justifyContent: 'space-between',
                  alignItems: 'center',
                  fontSize: 11,
                  color: 'var(--text-muted)',
                  marginTop: 'auto',
                }}
              >
                <span>Status: {sig.status}</span>
                <span>{formatShortDate(sig.dataTimestamp, true)}</span>
              </div>

              {sig.status === 'ACTIVE' && (
                <div style={{ display: 'flex', gap: 8 }}>
                  <button type="button" className="btn-ghost" style={{ flex: 1 }} onClick={() => onReject(sig.id)}>
                    <XCircle size={14} /> Reject
                  </button>
                  <button type="button" className="btn-primary" style={{ flex: 1.5 }} onClick={() => onApprove(sig.id)}>
                    <CheckCircle2 size={14} /> Approve & Execute
                  </button>
                </div>
              )}
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
