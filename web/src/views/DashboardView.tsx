import {
  Activity,
  AlertTriangle,
  CheckCircle2,
  Layers,
  Shield,
  ShieldAlert,
  TrendingUp,
  Wallet,
  XCircle,
} from 'lucide-react';
import type { DashboardSummary, TradingSignal, WatchlistItem } from '../types/api';
import { formatInr, formatPercent, formatSignedInr } from '../utils/format';
import { AiRadarCard } from '../components/AiRadarCard';
import { AssetAllocationDonut } from '../components/AssetAllocationDonut';
import { MarketSentimentGauge } from '../components/MarketSentimentGauge';
import { MiniSparkline } from '../components/MiniSparkline';
import { PortfolioChart } from '../components/PortfolioChart';
import { StatCard } from '../components/StatCard';

interface DashboardViewProps {
  dashboard: DashboardSummary;
  watchlist: WatchlistItem[];
  vixLevel?: number;
  scanning: boolean;
  onScanMarket: () => void;
  onApproveSignal: (id: string) => void;
  onRejectSignal: (id: string) => void;
  onToggleKillSwitch: (activate: boolean) => void;
  onSelectStock: (symbol: string) => void;
  onNavigateSignals: () => void;
}

const AVATAR_COLORS = ['#f59e0b', '#00d2ff', '#a855f7', '#00f5a0', '#38bdf8'];

export function DashboardView({
  dashboard,
  watchlist,
  vixLevel,
  scanning,
  onScanMarket,
  onApproveSignal,
  onRejectSignal,
  onToggleKillSwitch,
  onSelectStock,
  onNavigateSignals,
}: DashboardViewProps) {
  const { portfolio, riskSettings, activeSignals, openPositions, indices, todayPnl } = dashboard;
  const pnlPct = portfolio.totalCapital > 0 ? (todayPnl / portfolio.totalCapital) * 100 : 0;

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 18 }}>
      {/* Emergency Kill Switch Strip */}
      <div
        className="cyber-card"
        style={{
          padding: '12px 18px',
          display: 'flex',
          alignItems: 'center',
          justifyContent: 'space-between',
          gap: 12,
          flexWrap: 'wrap',
          borderColor: riskSettings.emergencyKillSwitch ? 'rgba(255,73,97,0.55)' : 'var(--border-subtle)',
          background: riskSettings.emergencyKillSwitch
            ? 'rgba(255,73,97,0.08)'
            : 'var(--bg-card)',
        }}
      >
        <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
          <div
            style={{
              width: 34,
              height: 34,
              borderRadius: 10,
              background: riskSettings.emergencyKillSwitch ? 'var(--neon-red-dim)' : 'var(--neon-teal-dim)',
              color: riskSettings.emergencyKillSwitch ? 'var(--neon-red)' : 'var(--neon-teal)',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
            }}
          >
            {riskSettings.emergencyKillSwitch ? <ShieldAlert size={18} /> : <Shield size={18} />}
          </div>
          <div>
            <div style={{ fontSize: 13, fontWeight: 700 }}>
              Emergency Risk Guard · Max {(riskSettings.maxRiskPerTradePct * 100).toFixed(1)}% Risk / Trade
            </div>
            <div
              style={{
                fontSize: 11,
                color: riskSettings.emergencyKillSwitch ? 'var(--neon-red)' : 'var(--neon-teal)',
              }}
            >
              {riskSettings.emergencyKillSwitch
                ? 'HALTED: Deterministic Risk Engine has blocked all order executions.'
                : `NOMINAL: 1:${riskSettings.minRiskRewardRatio} Min R:R · Up to ${riskSettings.maxOpenPositions} simultaneous positions`}
            </div>
          </div>
        </div>

        <button
          type="button"
          className={riskSettings.emergencyKillSwitch ? 'btn-primary' : 'btn-danger'}
          onClick={() => onToggleKillSwitch(!riskSettings.emergencyKillSwitch)}
        >
          <AlertTriangle size={14} />
          {riskSettings.emergencyKillSwitch ? 'Resume Trading' : 'Activate Kill Switch'}
        </button>
      </div>

      {/* Top 4 KPI Stat Cards */}
      <div className="kpi-grid">
        <StatCard
          title="Total Portfolio"
          value={formatInr(portfolio.totalCapital, 0)}
          badgeText={portfolio.mode}
          isPositive
          accentColor="#00f5a0"
          iconBg="rgba(0,245,160,0.14)"
          icon={<Wallet size={16} />}
          sparkline={[88, 91, 90, 94, 96, 98, 100]}
          subLabel="EQUITY"
        />
        <StatCard
          title="Available Cash"
          value={formatInr(portfolio.cashBalance, 0)}
          badgeText={formatPercent(pnlPct)}
          isPositive={todayPnl >= 0}
          accentColor={todayPnl >= 0 ? '#00f5a0' : '#ff4961'}
          iconBg={todayPnl >= 0 ? 'rgba(0,245,160,0.14)' : 'rgba(255,73,97,0.14)'}
          icon={<TrendingUp size={16} />}
          sparkline={[42, 44, 43, 47, 46, 50, 52]}
          subLabel={`P&L ${formatSignedInr(todayPnl, 0)}`}
        />
        <StatCard
          title="AI Signals"
          value={String(activeSignals.length)}
          badgeText="SCANNER"
          isPositive
          accentColor="#a855f7"
          iconBg="rgba(168,85,247,0.15)"
          icon={<Activity size={16} />}
          sparkline={[2, 3, 2, 4, 3, 5, Math.max(activeSignals.length, 2)]}
          subLabel="ACTIVE"
        />
        <StatCard
          title="Open Positions"
          value={String(openPositions.length)}
          badgeText={`MAX ${riskSettings.maxOpenPositions}`}
          isPositive
          accentColor="#00d2ff"
          iconBg="rgba(0,210,255,0.15)"
          icon={<Layers size={16} />}
          sparkline={[1, 2, 2, 3, 2, 3, Math.max(openPositions.length, 1)]}
          subLabel={`MARGIN ${formatInr(portfolio.allocatedMargin, 0)}`}
        />
      </div>

      {/* Market Indices Strip */}
      <div
        style={{
          display: 'grid',
          gridTemplateColumns: 'repeat(auto-fit, minmax(220px, 1fr))',
          gap: 12,
        }}
      >
        {indices.map((idx) => {
          const pos = idx.change >= 0;
          return (
            <div
              key={idx.symbol}
              className="cyber-card"
              style={{ padding: '12px 16px', display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}
            >
              <div>
                <div style={{ fontSize: 11, fontWeight: 700, color: 'var(--text-secondary)' }}>{idx.symbol}</div>
                <div className="mono" style={{ fontSize: 17, fontWeight: 800, marginTop: 2 }}>
                  {idx.currentPrice.toLocaleString('en-IN', { minimumFractionDigits: 2 })}
                </div>
              </div>
              <div style={{ textAlign: 'right' }}>
                <span className={`pill ${pos ? 'pill-green' : 'pill-red'}`}>
                  {pos ? '+' : ''}
                  {idx.change.toFixed(2)} ({formatPercent(idx.changePercent)})
                </span>
                <div style={{ fontSize: 10, color: 'var(--text-muted)', marginTop: 4 }}>
                  H {idx.high.toLocaleString('en-IN')} · L {idx.low.toLocaleString('en-IN')}
                </div>
              </div>
            </div>
          );
        })}
      </div>

      {/* Middle Bento Grid: Portfolio Performance + Right Column (Allocation & Sentiment) */}
      <div className="dashboard-mid-grid">
        <PortfolioChart totalCapital={portfolio.totalCapital} todayPnl={todayPnl} />
        <div className="stack-col">
          <AssetAllocationDonut portfolio={portfolio} positions={openPositions} />
          <MarketSentimentGauge sentiment={dashboard.marketSentiment} vixLevel={vixLevel} />
        </div>
      </div>

      {/* Bottom Bento Grid: Top Markets Table + AI Signals Radar */}
      <div className="dashboard-bottom-grid">
        <div className="cyber-card">
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 12 }}>
            <span className="card-label">Top Markets (Watched NSE Equities)</span>
            <span style={{ fontSize: 11, color: 'var(--text-muted)' }}>Click any stock for interactive chart</span>
          </div>

          {watchlist.length === 0 ? (
            <div style={{ padding: 24, textAlign: 'center', color: 'var(--text-secondary)', fontSize: 13 }}>
              No stocks on your watchlist yet. Visit Markets to add NSE equities.
            </div>
          ) : (
            <div style={{ display: 'flex', flexDirection: 'column', gap: 4 }}>
              {watchlist.slice(0, 6).map((item, idx) => {
                const pos = item.change >= 0;
                const color = pos ? '#00f5a0' : '#ff4961';
                const avatar = AVATAR_COLORS[idx % AVATAR_COLORS.length];
                const spark = pos ? [10, 11, 13, 12, 15, 16, 18] : [18, 17, 15, 16, 13, 12, 10];
                return (
                  <div
                    key={item.id}
                    onClick={() => onSelectStock(item.symbol)}
                    style={{
                      display: 'grid',
                      gridTemplateColumns: '1.5fr 1fr auto auto',
                      alignItems: 'center',
                      gap: 12,
                      padding: '10px 8px',
                      borderRadius: 10,
                      cursor: 'pointer',
                      borderBottom: idx < Math.min(watchlist.length, 6) - 1 ? '1px solid var(--border-subtle)' : 'none',
                    }}
                    onMouseEnter={(e) => {
                      e.currentTarget.style.background = 'rgba(255,255,255,0.03)';
                    }}
                    onMouseLeave={(e) => {
                      e.currentTarget.style.background = 'transparent';
                    }}
                  >
                    <div style={{ display: 'flex', alignItems: 'center', gap: 10, minWidth: 0 }}>
                      <div
                        style={{
                          width: 34,
                          height: 34,
                          borderRadius: '50%',
                          background: `${avatar}26`,
                          color: avatar,
                          display: 'flex',
                          alignItems: 'center',
                          justifyContent: 'center',
                          fontWeight: 800,
                          fontSize: 12,
                          flexShrink: 0,
                        }}
                      >
                        {item.symbol.slice(0, 2)}
                      </div>
                      <div style={{ minWidth: 0 }}>
                        <div style={{ fontWeight: 700, fontSize: 13 }}>{item.symbol}</div>
                        <div
                          style={{
                            fontSize: 11,
                            color: 'var(--text-secondary)',
                            whiteSpace: 'nowrap',
                            overflow: 'hidden',
                            textOverflow: 'ellipsis',
                          }}
                        >
                          {item.companyName}
                        </div>
                      </div>
                    </div>

                    <div className="mono" style={{ textAlign: 'right', fontWeight: 700, fontSize: 13 }}>
                      {formatInr(item.cmp)}
                    </div>

                    <span className={`pill ${pos ? 'pill-green' : 'pill-red'}`}>
                      {formatPercent(item.changePercent)}
                    </span>

                    <MiniSparkline data={spark} color={color} width={64} height={24} showFill={false} />
                  </div>
                );
              })}
            </div>
          )}
        </div>

        <AiRadarCard
          activeSignalCount={activeSignals.length}
          scanning={scanning}
          onScanMarket={onScanMarket}
          onViewSignals={onNavigateSignals}
        />
      </div>

      {/* Active AI Purchase Signals Section */}
      <div className="cyber-card">
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 14 }}>
          <span className="card-label">AI Proposed Trade Signals ({activeSignals.length})</span>
          <button type="button" className="btn-ghost" onClick={onNavigateSignals}>
            Open Signal Queue
          </button>
        </div>

        {activeSignals.length === 0 ? (
          <div style={{ padding: 20, textAlign: 'center', color: 'var(--text-secondary)', fontSize: 13 }}>
            No pending active signals. Click <strong>Scan NSE Universe</strong> above to evaluate 35+ stocks.
          </div>
        ) : (
          <div
            style={{
              display: 'grid',
              gridTemplateColumns: 'repeat(auto-fill, minmax(310px, 1fr))',
              gap: 14,
            }}
          >
            {activeSignals.slice(0, 6).map((signal) => (
              <SignalCompactCard
                key={signal.id}
                signal={signal}
                onApprove={() => onApproveSignal(signal.id)}
                onReject={() => onRejectSignal(signal.id)}
                onSelect={() => onSelectStock(signal.symbol)}
              />
            ))}
          </div>
        )}
      </div>

      {/* Open Positions */}
      {openPositions.length > 0 && (
        <div className="cyber-card">
          <div style={{ marginBottom: 12 }}>
            <span className="card-label">Active Open Positions ({openPositions.length})</span>
          </div>
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(260px, 1fr))', gap: 12 }}>
            {openPositions.map((pos) => {
              const up = pos.unrealizedPnl >= 0;
              return (
                <div
                  key={pos.id}
                  onClick={() => onSelectStock(pos.symbol)}
                  style={{
                    background: 'var(--bg-elevated)',
                    border: '1px solid var(--border-subtle)',
                    borderRadius: 12,
                    padding: 14,
                    cursor: 'pointer',
                    display: 'flex',
                    justifyContent: 'space-between',
                    alignItems: 'center',
                  }}
                >
                  <div>
                    <div style={{ fontWeight: 800, fontSize: 14 }}>{pos.symbol}</div>
                    <div style={{ fontSize: 11, color: 'var(--text-secondary)' }}>
                      {pos.quantity} Qty · Avg {formatInr(pos.avgEntryPrice)}
                    </div>
                  </div>
                  <div style={{ textAlign: 'right' }}>
                    <div className="mono" style={{ fontSize: 13, fontWeight: 700 }}>
                      {formatInr(pos.currentPrice)}
                    </div>
                    <div
                      className="mono"
                      style={{
                        fontSize: 12,
                        fontWeight: 700,
                        color: up ? 'var(--neon-teal)' : 'var(--neon-red)',
                      }}
                    >
                      {formatSignedInr(pos.unrealizedPnl)}
                    </div>
                  </div>
                </div>
              );
            })}
          </div>
        </div>
      )}
    </div>
  );
}

function SignalCompactCard({
  signal,
  onApprove,
  onReject,
  onSelect,
}: {
  signal: TradingSignal;
  onApprove: () => void;
  onReject: () => void;
  onSelect: () => void;
}) {
  return (
    <div
      style={{
        background: 'var(--bg-elevated)',
        border: '1px solid var(--border-subtle)',
        borderRadius: 14,
        padding: 14,
        display: 'flex',
        flexDirection: 'column',
        gap: 10,
      }}
    >
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
        <div
          onClick={onSelect}
          style={{ display: 'flex', alignItems: 'center', gap: 8, cursor: 'pointer' }}
        >
          <span style={{ fontWeight: 800, fontSize: 16 }}>{signal.symbol}</span>
          <span className="pill pill-cyan">{signal.strategy}</span>
        </div>
        <span className="pill pill-green">R:R 1:{signal.riskRewardRatio.toFixed(1)}</span>
      </div>

      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(3, 1fr)', gap: 8, fontSize: 12 }}>
        <div>
          <div style={{ fontSize: 10, color: 'var(--text-muted)' }}>ENTRY</div>
          <div className="mono" style={{ fontWeight: 700 }}>{formatInr(signal.suggestedEntry)}</div>
        </div>
        <div>
          <div style={{ fontSize: 10, color: 'var(--text-muted)' }}>STOP LOSS</div>
          <div className="mono" style={{ fontWeight: 700, color: 'var(--neon-red)' }}>
            {formatInr(signal.stopLoss)}
          </div>
        </div>
        <div>
          <div style={{ fontSize: 10, color: 'var(--text-muted)' }}>TARGET</div>
          <div className="mono" style={{ fontWeight: 700, color: 'var(--neon-teal)' }}>
            {formatInr(signal.targetPrice)}
          </div>
        </div>
      </div>

      <p style={{ fontSize: 12, color: 'var(--text-secondary)', lineHeight: 1.45 }}>
        {signal.agentReasoning}
      </p>

      <div style={{ display: 'flex', gap: 8, marginTop: 'auto' }}>
        <button type="button" className="btn-ghost" style={{ flex: 1 }} onClick={onReject}>
          <XCircle size={14} /> Reject
        </button>
        <button type="button" className="btn-primary" style={{ flex: 1.5 }} onClick={onApprove}>
          <CheckCircle2 size={14} /> Approve & Execute
        </button>
      </div>
    </div>
  );
}
