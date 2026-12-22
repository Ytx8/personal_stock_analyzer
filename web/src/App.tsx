import { useCallback, useEffect, useState } from 'react';
import {
  Activity,
  Bot,
  CandlestickChart,
  LayoutDashboard,
  LineChart,
  Lock,
  Play,
  RefreshCw,
  Settings,
  Shield,
  Sparkles,
  TrendingUp,
} from 'lucide-react';
import type {
  AiDailyInsight,
  BacktestReport,
  DashboardSummary,
  RunBacktestRequest,
  TradingSignal,
  UserRiskSettings,
  WatchlistItem,
} from './types/api';
import { api, resetBackendResolution, type WakeUpProgress } from './api/client';
import { AiCopilotView } from './views/AiCopilotView';
import { BacktestView } from './views/BacktestView';
import { DashboardView } from './views/DashboardView';
import { MarketsView } from './views/MarketsView';
import { SettingsView } from './views/SettingsView';
import { SignalsView } from './views/SignalsView';
import { StockDetailView } from './views/StockDetailView';

type NavTab = 'DASHBOARD' | 'MARKETS' | 'SIGNALS' | 'BACKTEST' | 'AI_COPILOT' | 'SETTINGS';

const NAV_ITEMS: Array<{ id: NavTab; label: string; icon: typeof LayoutDashboard }> = [
  { id: 'DASHBOARD', label: 'Dashboard', icon: LayoutDashboard },
  { id: 'MARKETS', label: 'Markets', icon: CandlestickChart },
  { id: 'SIGNALS', label: 'AI Signals', icon: Activity },
  { id: 'BACKTEST', label: 'Backtest', icon: Play },
  { id: 'AI_COPILOT', label: 'AI Copilot', icon: Bot },
  { id: 'SETTINGS', label: 'Settings', icon: Settings },
];

export function App() {
  const [tab, setTab] = useState<NavTab>('DASHBOARD');
  const [selectedSymbol, setSelectedSymbol] = useState<string | null>(null);

  const [dashboard, setDashboard] = useState<DashboardSummary | null>(null);
  const [watchlist, setWatchlist] = useState<WatchlistItem[]>([]);
  const [signals, setSignals] = useState<TradingSignal[]>([]);
  const [insights, setInsights] = useState<AiDailyInsight | null>(null);
  const [backtestReport, setBacktestReport] = useState<BacktestReport | null>(null);

  const [loading, setLoading] = useState(true);
  const [wakeStatus, setWakeStatus] = useState<WakeUpProgress | null>(null);
  const [scanning, setScanning] = useState(false);
  const [backtestRunning, setBacktestRunning] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [toast, setToast] = useState<string | null>(null);

  const showToast = useCallback((msg: string) => {
    setToast(msg);
    setTimeout(() => {
      setToast((curr) => (curr === msg ? null : curr));
    }, 4500);
  }, []);

  const loadAll = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      await api.wakeUp((progress) => setWakeStatus(progress), 90000);
      setWakeStatus(null);
      const [dashData, wlData, sigData, insightData] = await Promise.all([
        api.getDashboard(),
        api.getWatchlist().catch(() => [] as WatchlistItem[]),
        api.getSignals().catch(() => [] as TradingSignal[]),
        api.getAiInsights().catch(() => null),
      ]);
      setDashboard(dashData);
      setWatchlist(wlData);
      setSignals(sigData);
      setInsights(insightData);
    } catch (err) {
      setWakeStatus(null);
      setError(err instanceof Error ? err.message : 'Unable to connect to backend');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadAll();
  }, [loadAll]);

  // Keep Render backend warm while the dashboard tab stays open & visible
  useEffect(() => {
    const keepAliveId = setInterval(() => {
      if (document.visibilityState === 'visible') {
        api.health().catch(() => {});
      }
    }, 10 * 60 * 1000);
    return () => clearInterval(keepAliveId);
  }, []);

  async function handleScanMarket() {
    setScanning(true);
    try {
      const res = await api.triggerScan();
      showToast(`Scanned ${res.totalScanned} NSE stocks · Generated ${res.newSignalsGenerated} new signals`);
      await loadAll();
    } catch (err) {
      showToast(`Scan failed: ${err instanceof Error ? err.message : 'Unknown error'}`);
    } finally {
      setScanning(false);
    }
  }

  async function handleSignalAction(signalId: string, action: 'APPROVE' | 'REJECT') {
    try {
      const res = await api.actOnSignal(signalId, action);
      showToast(res.message || `Signal ${action === 'APPROVE' ? 'approved & placed' : 'rejected'}`);
      await loadAll();
    } catch (err) {
      showToast(err instanceof Error ? err.message : 'Signal action failed');
    }
  }

  async function handleToggleKillSwitch(activate: boolean) {
    try {
      const res = await api.toggleKillSwitch(activate);
      showToast(res.message);
      await loadAll();
    } catch (err) {
      showToast(err instanceof Error ? err.message : 'Failed to toggle kill switch');
    }
  }

  async function handleAddWatchlist(symbol: string): Promise<boolean> {
    try {
      const updated = await api.addToWatchlist(symbol);
      setWatchlist(updated);
      showToast(`Added ${symbol} to watchlist`);
      return true;
    } catch (err) {
      showToast(err instanceof Error ? err.message : `Could not add ${symbol}`);
      return false;
    }
  }

  async function handleRemoveWatchlist(symbol: string): Promise<boolean> {
    try {
      await api.removeFromWatchlist(symbol);
      setWatchlist((prev) => prev.filter((item) => item.symbol !== symbol));
      showToast(`Removed ${symbol} from watchlist`);
      return true;
    } catch (err) {
      showToast(err instanceof Error ? err.message : `Could not remove ${symbol}`);
      return false;
    }
  }

  async function handleToggleWatchlistFromDetail(symbol: string, currentlyWatched: boolean): Promise<boolean> {
    if (currentlyWatched) {
      return handleRemoveWatchlist(symbol);
    }
    return handleAddWatchlist(symbol);
  }

  async function handleRunBacktest(req: RunBacktestRequest) {
    setBacktestRunning(true);
    try {
      const rep = await api.runBacktest(req);
      setBacktestReport(rep);
    } catch (err) {
      showToast(err instanceof Error ? err.message : 'Backtest simulation failed');
    } finally {
      setBacktestRunning(false);
    }
  }

  async function handleUpdateCapital(capital: number) {
    await api.updateCapital(capital);
    showToast(`Portfolio capital updated to ₹${capital.toLocaleString('en-IN')}`);
    await loadAll();
  }

  async function handleUpdateRisk(settings: UserRiskSettings) {
    await api.updateRiskSettings(settings);
    showToast('Risk engine parameters saved');
    await loadAll();
  }

  const topSignal = dashboard?.activeSignals[0];

  return (
    <div className="app-shell">
      {/* Left Desktop Sidebar */}
      <aside className="sidebar">
        <div>
          <div className="brand-row">
            <div className="brand-logo">
              <TrendingUp size={18} />
            </div>
            <div>
              <div className="brand-title">Personal AI Trading</div>
              <div className="brand-sub">NSE / BSE • INR ₹</div>
            </div>
          </div>

          <nav className="nav-list">
            {NAV_ITEMS.map((item) => {
              const Icon = item.icon;
              const isActive = !selectedSymbol && tab === item.id;
              return (
                <button
                  key={item.id}
                  type="button"
                  className={`nav-btn ${isActive ? 'active' : ''}`}
                  onClick={() => {
                    setSelectedSymbol(null);
                    setTab(item.id);
                  }}
                >
                  <Icon size={16} />
                  <span>{item.label}</span>
                </button>
              );
            })}
          </nav>
        </div>

        {/* Highlighted AI Signal Card in Sidebar (matching reference design) */}
        <div className="sidebar-signal-box">
          <div style={{ fontSize: 10, fontWeight: 700, color: 'var(--neon-teal)', letterSpacing: 1 }}>
            AI SIGNAL RADAR
          </div>
          <div style={{ fontSize: 15, fontWeight: 800 }}>
            {topSignal ? `${topSignal.symbol} · ${topSignal.direction}` : 'SCAN READY'}
          </div>
          <div
            style={{
              width: 58,
              height: 58,
              borderRadius: '50%',
              background: 'var(--neon-teal-dim)',
              border: '1px solid rgba(0,245,160,0.45)',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
              color: 'var(--neon-teal)',
            }}
          >
            <Sparkles size={24} />
          </div>
          <div style={{ width: '100%' }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: 11, marginBottom: 4 }}>
              <span style={{ color: 'var(--text-secondary)' }}>Confidence</span>
              <span className="mono" style={{ fontWeight: 700 }}>
                {topSignal ? `${Math.round(topSignal.confidenceScore * 100)}%` : '—'}
              </span>
            </div>
            <div style={{ height: 5, background: 'var(--bg-canvas)', borderRadius: 99, overflow: 'hidden' }}>
              <div
                style={{
                  width: `${topSignal ? Math.round(topSignal.confidenceScore * 100) : 70}%`,
                  height: '100%',
                  background: 'var(--neon-teal)',
                }}
              />
            </div>
          </div>
          <button
            type="button"
            className="btn-ghost"
            style={{ width: '100%' }}
            onClick={() => {
              if (topSignal) {
                setSelectedSymbol(topSignal.symbol);
              } else {
                setSelectedSymbol(null);
                setTab('SIGNALS');
              }
            }}
          >
            {topSignal ? `Inspect ${topSignal.symbol}` : 'View Signals'}
          </button>
        </div>
      </aside>

      {/* Main Workspace */}
      <div className="main-area">
        <header className="topbar">
          <div className="topbar-title">
            <h1>
              {selectedSymbol
                ? `${selectedSymbol} · Equity Terminal`
                : NAV_ITEMS.find((n) => n.id === tab)?.label || 'Dashboard'}
            </h1>
            <p>Personal AI Trading Assistant · NSE / BSE Equities</p>
          </div>

          <div className="topbar-actions">
            <span className="pill pill-green">INR ₹</span>
            {dashboard && (
              <span className="pill pill-cyan">
                {dashboard.marketStatus.replace('_', ' ')}
              </span>
            )}
            <button type="button" className="btn-primary" disabled={scanning} onClick={handleScanMarket}>
              <RefreshCw size={14} />
              {scanning ? 'Scanning...' : 'Scan Market'}
            </button>
            <button
              type="button"
              className="btn-ghost"
              onClick={() => {
                resetBackendResolution();
                loadAll();
              }}
              disabled={loading}
            >
              Refresh
            </button>
          </div>
        </header>

        <main className="content-container">
          {toast && (
            <div
              className="cyber-card"
              style={{
                padding: '10px 16px',
                borderColor: 'var(--border-glow)',
                color: 'var(--neon-teal)',
                fontSize: 13,
                fontWeight: 600,
              }}
            >
              {toast}
            </div>
          )}

          {loading && !dashboard ? (
            <div
              className="cyber-card"
              style={{
                padding: 44,
                textAlign: 'center',
                display: 'flex',
                flexDirection: 'column',
                alignItems: 'center',
                gap: 12,
              }}
            >
              <div
                style={{
                  width: 48,
                  height: 48,
                  borderRadius: '50%',
                  background: 'var(--neon-teal-dim)',
                  border: '1px solid rgba(0,245,160,0.4)',
                  display: 'flex',
                  alignItems: 'center',
                  justifyContent: 'center',
                  color: 'var(--neon-teal)',
                }}
              >
                <RefreshCw size={22} className="radar-pulse" />
              </div>
              <div style={{ fontSize: 16, fontWeight: 700 }}>
                {wakeStatus
                  ? `Waking up backend server (Attempt #${wakeStatus.attempt} · ${wakeStatus.elapsedSec}s)...`
                  : 'Connecting to Personal Stock Analyzer backend...'}
              </div>
              <div style={{ fontSize: 12, color: 'var(--text-secondary)', maxWidth: 480, lineHeight: 1.5 }}>
                Calling <span className="mono" style={{ color: 'var(--neon-teal)' }}>{wakeStatus?.targetUrl || 'https://personal-stock-analyzer.onrender.com'}</span>.
                Render free-tier instances sleep after inactivity and typically take 20–50 seconds to wake up. Your dashboard will load automatically.
              </div>
            </div>
          ) : error && !dashboard ? (
            <div className="cyber-card" style={{ padding: 36, textAlign: 'center' }}>
              <div style={{ color: 'var(--neon-red)', fontWeight: 700, fontSize: 16, marginBottom: 8 }}>
                Backend Connection Error
              </div>
              <div style={{ color: 'var(--text-secondary)', fontSize: 13, marginBottom: 16 }}>{error}</div>
              <div style={{ display: 'flex', gap: 10, justifyContent: 'center' }}>
                <button type="button" className="btn-primary" onClick={loadAll}>
                  Retry Connection
                </button>
                <button type="button" className="btn-ghost" onClick={() => setTab('SETTINGS')}>
                  Configure Server URL
                </button>
              </div>
            </div>
          ) : selectedSymbol ? (
            <StockDetailView
              symbol={selectedSymbol}
              onBack={() => setSelectedSymbol(null)}
              onToggleWatchlist={handleToggleWatchlistFromDetail}
            />
          ) : (
            <>
              {tab === 'DASHBOARD' && dashboard && (
                <DashboardView
                  dashboard={dashboard}
                  watchlist={watchlist}
                  vixLevel={insights?.vixLevel}
                  scanning={scanning}
                  onScanMarket={handleScanMarket}
                  onApproveSignal={(id) => handleSignalAction(id, 'APPROVE')}
                  onRejectSignal={(id) => handleSignalAction(id, 'REJECT')}
                  onToggleKillSwitch={handleToggleKillSwitch}
                  onSelectStock={(sym) => setSelectedSymbol(sym)}
                  onNavigateSignals={() => setTab('SIGNALS')}
                />
              )}

              {tab === 'MARKETS' && (
                <MarketsView
                  watchlist={watchlist}
                  loading={loading}
                  onRefresh={loadAll}
                  onAddSymbol={handleAddWatchlist}
                  onRemoveSymbol={handleRemoveWatchlist}
                  onSelectStock={(sym) => setSelectedSymbol(sym)}
                />
              )}

              {tab === 'SIGNALS' && (
                <SignalsView
                  signals={signals}
                  scanning={scanning}
                  onScanMarket={handleScanMarket}
                  onApprove={(id) => handleSignalAction(id, 'APPROVE')}
                  onReject={(id) => handleSignalAction(id, 'REJECT')}
                  onSelectStock={(sym) => setSelectedSymbol(sym)}
                />
              )}

              {tab === 'BACKTEST' && (
                <BacktestView
                  report={backtestReport}
                  running={backtestRunning}
                  onRunBacktest={handleRunBacktest}
                />
              )}

              {tab === 'AI_COPILOT' && (
                <AiCopilotView insights={insights} onSelectStock={(sym) => setSelectedSymbol(sym)} />
              )}

              {tab === 'SETTINGS' && dashboard && (
                <SettingsView
                  riskSettings={dashboard.riskSettings}
                  portfolioCapital={dashboard.portfolio.totalCapital}
                  onUpdateCapital={handleUpdateCapital}
                  onUpdateRisk={handleUpdateRisk}
                  onConnectionSaved={loadAll}
                />
              )}
            </>
          )}

          {/* Bottom Trust Features Strip (matching reference footer) */}
          <footer
            className="cyber-card"
            style={{
              display: 'flex',
              justifyContent: 'space-around',
              flexWrap: 'wrap',
              gap: 16,
              padding: '14px 18px',
            }}
          >
            <FooterBadge icon={<LineChart size={16} />} text="REAL-TIME NSE DATA" />
            <FooterBadge icon={<Sparkles size={16} />} text="AI QUANT ANALYTICS" />
            <FooterBadge icon={<Shield size={16} />} text="SMART RISK ENGINE" />
            <FooterBadge icon={<Lock size={16} />} text="PERSONAL & SECURE" />
          </footer>
        </main>
      </div>

      {/* Bottom Mobile Navigation (shown on narrow screens) */}
      <nav className="mobile-nav-bar">
        {NAV_ITEMS.slice(0, 5).map((item) => {
          const Icon = item.icon;
          const active = !selectedSymbol && tab === item.id;
          return (
            <button
              key={item.id}
              type="button"
              onClick={() => {
                setSelectedSymbol(null);
                setTab(item.id);
              }}
              style={{
                background: 'transparent',
                border: 'none',
                color: active ? 'var(--neon-teal)' : 'var(--text-secondary)',
                display: 'flex',
                flexDirection: 'column',
                alignItems: 'center',
                gap: 3,
                fontSize: 10,
                fontWeight: active ? 700 : 500,
                cursor: 'pointer',
              }}
            >
              <Icon size={18} />
              <span>{item.label}</span>
            </button>
          );
        })}
      </nav>
    </div>
  );
}

function FooterBadge({ icon, text }: { icon: React.ReactNode; text: string }) {
  return (
    <div style={{ display: 'flex', alignItems: 'center', gap: 8, color: 'var(--text-secondary)', fontSize: 11, fontWeight: 700 }}>
      <span style={{ color: 'var(--neon-teal)', display: 'flex' }}>{icon}</span>
      <span>{text}</span>
    </div>
  );
}

export default App;
