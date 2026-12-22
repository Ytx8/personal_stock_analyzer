import { useState } from 'react';
import { Play } from 'lucide-react';
import type { BacktestReport, RunBacktestRequest } from '../types/api';
import { formatInr, formatPercent, formatShortDate, formatSignedInr } from '../utils/format';

const BACKTEST_STOCKS = [
  'RELIANCE', 'TCS', 'INFY', 'HDFCBANK', 'ICICIBANK', 'TATAMOTORS',
  'BHARTIARTL', 'LT', 'SBIN', 'BAJFINANCE', 'TITAN', 'SUNPHARMA',
  'TRENT', 'HAL', 'BEL', 'ITC', 'M&M', 'HCLTECH', 'MARUTI', 'ZOMATO',
];

const STRATEGIES: Array<RunBacktestRequest['strategy']> = ['SWING', 'LONG_TERM', 'INTRADAY'];
const CAPITAL_TIERS = [
  { label: '₹50,000', value: 50000 },
  { label: '₹1 Lakh', value: 100000 },
  { label: '₹2.5 Lakh', value: 250000 },
  { label: '₹5 Lakh', value: 500000 },
  { label: '₹10 Lakh', value: 1000000 },
];

interface BacktestViewProps {
  report: BacktestReport | null;
  running: boolean;
  onRunBacktest: (req: RunBacktestRequest) => void;
}

export function BacktestView({ report, running, onRunBacktest }: BacktestViewProps) {
  const [symbol, setSymbol] = useState(report?.symbol || 'RELIANCE');
  const [strategy, setStrategy] = useState<RunBacktestRequest['strategy']>(
    (report?.strategy as RunBacktestRequest['strategy']) || 'SWING'
  );
  const [capital, setCapital] = useState<number>(report?.initialCapital || 100000);
  const [timeframe, setTimeframe] = useState<string>('1M');

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
      <div className="cyber-card" style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
        <div className="card-label">Configure Strategy Simulation (With Real STT, GST, SEBI & Stamp Duty)</div>

        <div>
          <div style={{ fontSize: 11, color: 'var(--text-secondary)', marginBottom: 6 }}>EQUITY</div>
          <div style={{ display: 'flex', flexWrap: 'wrap', gap: 6 }}>
            {BACKTEST_STOCKS.map((sym) => (
              <button
                key={sym}
                type="button"
                className={`tf-btn ${symbol === sym ? 'active' : ''}`}
                style={{
                  border: '1px solid var(--border-subtle)',
                  padding: '6px 10px',
                }}
                onClick={() => setSymbol(sym)}
              >
                {sym}
              </button>
            ))}
          </div>
        </div>

        <div style={{ display: 'flex', flexWrap: 'wrap', gap: 20, alignItems: 'center' }}>
          <div>
            <div style={{ fontSize: 11, color: 'var(--text-secondary)', marginBottom: 6 }}>STRATEGY</div>
            <div className="tf-group">
              {STRATEGIES.map((s) => (
                <button
                  key={s}
                  type="button"
                  className={`tf-btn ${strategy === s ? 'active' : ''}`}
                  onClick={() => setStrategy(s)}
                >
                  {s}
                </button>
              ))}
            </div>
          </div>

          <div>
            <div style={{ fontSize: 11, color: 'var(--text-secondary)', marginBottom: 6 }}>PORTFOLIO CAPITAL</div>
            <div className="tf-group">
              {CAPITAL_TIERS.map((tier) => (
                <button
                  key={tier.value}
                  type="button"
                  className={`tf-btn ${capital === tier.value ? 'active' : ''}`}
                  onClick={() => setCapital(tier.value)}
                >
                  {tier.label}
                </button>
              ))}
            </div>
          </div>

          <div>
            <div style={{ fontSize: 11, color: 'var(--text-secondary)', marginBottom: 6 }}>HORIZON</div>
            <div className="tf-group">
              {['1W', '1M', '1Y'].map((tf) => (
                <button
                  key={tf}
                  type="button"
                  className={`tf-btn ${timeframe === tf ? 'active' : ''}`}
                  onClick={() => setTimeframe(tf)}
                >
                  {tf}
                </button>
              ))}
            </div>
          </div>
        </div>

        <div>
          <button
            type="button"
            className="btn-primary"
            disabled={running}
            onClick={() => onRunBacktest({ symbol, strategy, initialCapital: capital, timeframe })}
          >
            <Play size={14} />
            {running ? 'Simulating Historical Execution...' : `Run ${strategy} Backtest on ${symbol}`}
          </button>
        </div>
      </div>

      {report && (
        <>
          <div className="cyber-card">
            <div
              style={{
                display: 'flex',
                justifyContent: 'space-between',
                alignItems: 'center',
                flexWrap: 'wrap',
                gap: 12,
                paddingBottom: 14,
                borderBottom: '1px solid var(--border-subtle)',
              }}
            >
              <div>
                <div className="card-label">
                  FINAL SIMULATED EQUITY · {report.symbol} ({report.strategy})
                </div>
                <div className="mono" style={{ fontSize: 28, fontWeight: 800, marginTop: 4 }}>
                  {formatInr(report.finalEquity)}
                </div>
              </div>
              <span className={`pill ${report.netProfit >= 0 ? 'pill-green' : 'pill-red'}`} style={{ fontSize: 13 }}>
                {formatSignedInr(report.netProfit)} ({formatPercent(report.roiPercent)})
              </span>
            </div>

            <div
              style={{
                display: 'grid',
                gridTemplateColumns: 'repeat(auto-fit, minmax(150px, 1fr))',
                gap: 14,
                marginTop: 14,
              }}
            >
              <Metric label="Total Trades" value={String(report.totalTrades)} />
              <Metric
                label="Win Rate"
                value={`${report.winRatePercent.toFixed(1)}%`}
                color={report.winRatePercent >= 50 ? 'var(--neon-teal)' : undefined}
              />
              <Metric
                label="Profit Factor"
                value={report.profitFactor.toFixed(2)}
                color={report.profitFactor >= 1.5 ? 'var(--neon-teal)' : undefined}
              />
              <Metric
                label="Max Drawdown"
                value={`${report.maxDrawdownPercent.toFixed(2)}%`}
                color="var(--neon-red)"
              />
              <Metric label="Taxes & Brokerage" value={formatInr(report.totalChargesPaid)} />
              <Metric label="Sharpe Ratio" value={report.sharpeRatio.toFixed(2)} />
            </div>
          </div>

          <div className="cyber-card" style={{ padding: 0, overflow: 'hidden' }}>
            <div style={{ padding: '14px 18px', borderBottom: '1px solid var(--border-subtle)' }}>
              <span className="card-label">Executed Trades Ledger ({report.trades.length})</span>
            </div>
            <div style={{ overflowX: 'auto' }}>
              <table style={{ width: '100%', borderCollapse: 'collapse', fontSize: 12 }}>
                <thead>
                  <tr style={{ borderBottom: '1px solid var(--border-subtle)', color: 'var(--text-muted)', fontSize: 11 }}>
                    <th style={{ textAlign: 'left', padding: '10px 18px' }}>#</th>
                    <th style={{ textAlign: 'left', padding: '10px 12px' }}>OUTCOME</th>
                    <th style={{ textAlign: 'right', padding: '10px 12px' }}>QTY</th>
                    <th style={{ textAlign: 'right', padding: '10px 12px' }}>ENTRY</th>
                    <th style={{ textAlign: 'right', padding: '10px 12px' }}>EXIT</th>
                    <th style={{ textAlign: 'right', padding: '10px 12px' }}>CHARGES</th>
                    <th style={{ textAlign: 'right', padding: '10px 18px' }}>NET P&L</th>
                  </tr>
                </thead>
                <tbody>
                  {report.trades.map((t) => {
                    const win = t.netPnl >= 0;
                    return (
                      <tr key={t.tradeNumber} style={{ borderBottom: '1px solid var(--border-subtle)' }}>
                        <td className="mono" style={{ padding: '10px 18px' }}>
                          #{t.tradeNumber}
                          <div style={{ fontSize: 10, color: 'var(--text-muted)' }}>
                            {formatShortDate(t.entryDate)}
                          </div>
                        </td>
                        <td style={{ padding: '10px 12px' }}>
                          <span className={`pill ${win ? 'pill-green' : 'pill-red'}`}>{t.outcome}</span>
                        </td>
                        <td className="mono" style={{ padding: '10px 12px', textAlign: 'right' }}>{t.quantity}</td>
                        <td className="mono" style={{ padding: '10px 12px', textAlign: 'right' }}>
                          {formatInr(t.entryPrice)}
                        </td>
                        <td className="mono" style={{ padding: '10px 12px', textAlign: 'right' }}>
                          {formatInr(t.exitPrice)}
                        </td>
                        <td className="mono" style={{ padding: '10px 12px', textAlign: 'right', color: 'var(--text-secondary)' }}>
                          {formatInr(t.transactionCharges)}
                        </td>
                        <td
                          className="mono"
                          style={{
                            padding: '10px 18px',
                            textAlign: 'right',
                            fontWeight: 700,
                            color: win ? 'var(--neon-teal)' : 'var(--neon-red)',
                          }}
                        >
                          {formatSignedInr(t.netPnl)} ({formatPercent(t.returnPct)})
                        </td>
                      </tr>
                    );
                  })}
                </tbody>
              </table>
            </div>
          </div>
        </>
      )}
    </div>
  );
}

function Metric({ label, value, color }: { label: string; value: string; color?: string }) {
  return (
    <div>
      <div style={{ fontSize: 11, color: 'var(--text-secondary)' }}>{label}</div>
      <div className="mono" style={{ fontSize: 16, fontWeight: 800, marginTop: 3, color: color || '#ffffff' }}>
        {value}
      </div>
    </div>
  );
}
