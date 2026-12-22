import { useEffect, useState } from 'react';
import { ArrowLeft, Heart } from 'lucide-react';
import type { Candle, StockDetails } from '../types/api';
import { api } from '../api/client';
import { formatCompactNumber, formatInr, formatPercent, formatSignedInr } from '../utils/format';
import { InteractiveCandleChart } from '../components/InteractiveCandleChart';

interface StockDetailViewProps {
  symbol: string;
  onBack: () => void;
  onToggleWatchlist: (symbol: string, currentlyWatched: boolean) => Promise<boolean>;
}

export function StockDetailView({ symbol, onBack, onToggleWatchlist }: StockDetailViewProps) {
  const [details, setDetails] = useState<StockDetails | null>(null);
  const [candles, setCandles] = useState<Candle[]>([]);
  const [timeframe, setTimeframe] = useState('1M');
  const [loading, setLoading] = useState(true);
  const [chartLoading, setChartLoading] = useState(false);
  const [togglingWatchlist, setTogglingWatchlist] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    let active = true;
    setLoading(true);
    setError(null);

    Promise.all([
      api.getStockDetails(symbol),
      api.getCandles(symbol, timeframe).catch(() => [] as Candle[]),
    ])
      .then(([d, c]) => {
        if (!active) return;
        setDetails(d);
        setCandles(c);
      })
      .catch((err) => {
        if (!active) return;
        setError(err instanceof Error ? err.message : 'Failed to load stock details');
      })
      .finally(() => {
        if (active) setLoading(false);
      });

    return () => {
      active = false;
    };
  }, [symbol]);

  async function handleTimeframeChange(tf: string) {
    setTimeframe(tf);
    setChartLoading(true);
    try {
      const c = await api.getCandles(symbol, tf);
      setCandles(c);
    } finally {
      setChartLoading(false);
    }
  }

  if (loading) {
    return (
      <div className="cyber-card" style={{ padding: 48, textAlign: 'center', color: 'var(--text-secondary)' }}>
        Loading {symbol} market data & technicals...
      </div>
    );
  }

  if (error || !details) {
    return (
      <div className="cyber-card" style={{ padding: 36, textAlign: 'center' }}>
        <div style={{ color: 'var(--neon-red)', fontWeight: 700, marginBottom: 8 }}>Stock Data Unavailable</div>
        <div style={{ color: 'var(--text-secondary)', fontSize: 13, marginBottom: 16 }}>{error}</div>
        <button type="button" className="btn-ghost" onClick={onBack}>
          <ArrowLeft size={14} /> Back
        </button>
      </div>
    );
  }

  const pos = details.change >= 0;
  const dayPct = ((details.cmp - details.dayLow) / Math.max(details.dayHigh - details.dayLow, 0.01)) * 100;
  const yearPct = ((details.cmp - details.yearLow) / Math.max(details.yearHigh - details.yearLow, 0.01)) * 100;

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
      {/* Header */}
      <div
        className="cyber-card"
        style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 14 }}
      >
        <div style={{ display: 'flex', alignItems: 'center', gap: 14 }}>
          <button type="button" className="btn-ghost" onClick={onBack}>
            <ArrowLeft size={15} /> Back
          </button>
          <div>
            <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
              <span style={{ fontSize: 22, fontWeight: 800 }}>{details.symbol}</span>
              <span className="pill pill-cyan">{details.exchange}</span>
              {details.sector && <span className="pill pill-purple">{details.sector}</span>}
            </div>
            <div style={{ fontSize: 12, color: 'var(--text-secondary)' }}>{details.companyName}</div>
          </div>
        </div>

        <div style={{ display: 'flex', alignItems: 'center', gap: 16 }}>
          <div style={{ textAlign: 'right' }}>
            <div className="mono" style={{ fontSize: 26, fontWeight: 800 }}>{formatInr(details.cmp)}</div>
            <span className={`pill ${pos ? 'pill-green' : 'pill-red'}`}>
              {formatSignedInr(details.change)} ({formatPercent(details.changePercent)})
            </span>
          </div>

          <button
            type="button"
            className="btn-ghost"
            disabled={togglingWatchlist}
            onClick={async () => {
              const wasWatched = details.isWatched;
              setTogglingWatchlist(true);
              try {
                const succeeded = await onToggleWatchlist(details.symbol, wasWatched);
                if (succeeded) {
                  setDetails((prev) => (prev ? { ...prev, isWatched: !wasWatched } : prev));
                }
              } finally {
                setTogglingWatchlist(false);
              }
            }}
          >
            <Heart
              size={15}
              color={details.isWatched ? '#ff4961' : 'var(--text-secondary)'}
              fill={details.isWatched ? '#ff4961' : 'none'}
            />
            {details.isWatched ? 'Watched' : 'Watch'}
          </button>
        </div>
      </div>

      {/* Interactive Chart */}
      <InteractiveCandleChart
        symbol={details.symbol}
        candles={candles}
        timeframe={timeframe}
        onTimeframeChange={handleTimeframeChange}
        loading={chartLoading}
      />

      {/* Fundamentals + Technicals + Price Ranges */}
      <div
        style={{
          display: 'grid',
          gridTemplateColumns: 'repeat(auto-fit, minmax(290px, 1fr))',
          gap: 16,
        }}
      >
        <div className="cyber-card" style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
          <span className="card-label">Price Ranges</span>
          <RangeRow label="Day Range" low={details.dayLow} high={details.dayHigh} current={details.cmp} pct={dayPct} />
          <RangeRow label="52-Week Range" low={details.yearLow} high={details.yearHigh} current={details.cmp} pct={yearPct} />
        </div>

        <div className="cyber-card" style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
          <span className="card-label">Key Fundamentals</span>
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(3, 1fr)', gap: 12 }}>
            <Stat label="P/E Ratio" value={details.peRatio.toFixed(1)} />
            <Stat label="Market Cap" value={`₹${details.marketCapCr.toLocaleString('en-IN')} Cr`} />
            <Stat label="Debt/Equity" value={details.debtToEquity.toFixed(2)} />
            <Stat label="ROCE" value={`${details.roce.toFixed(1)}%`} highlight={details.roce > 15} />
            <Stat label="ROE" value={`${details.roe.toFixed(1)}%`} highlight={details.roe > 15} />
            <Stat label="Volume" value={formatCompactNumber(details.volume)} />
          </div>
        </div>

        <div className="cyber-card" style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
          <span className="card-label">Technical Indicators</span>
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(3, 1fr)', gap: 12 }}>
            <Stat label="20 EMA" value={formatInr(details.ema20, 1)} />
            <Stat label="50 EMA" value={formatInr(details.ema50, 1)} />
            <Stat
              label="RSI (14)"
              value={details.rsi14.toFixed(1)}
              highlight={details.rsi14 >= 50 && details.rsi14 <= 65}
            />
          </div>
          <div>
            <span className="pill pill-green">MACD: {details.macdStatus.replace(/_/g, ' ')}</span>
          </div>
        </div>
      </div>

      <div className="cyber-card" style={{ fontSize: 13, color: 'var(--text-secondary)', lineHeight: 1.6 }}>
        {details.summary}
      </div>
    </div>
  );
}

function RangeRow({ label, low, high, current, pct }: { label: string; low: number; high: number; current: number; pct: number }) {
  const clamped = Math.max(0, Math.min(100, pct));
  return (
    <div>
      <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: 12, marginBottom: 6 }}>
        <span style={{ fontWeight: 600 }}>{label}</span>
        <span className="mono" style={{ color: 'var(--neon-teal)', fontWeight: 700 }}>{formatInr(current, 1)}</span>
      </div>
      <div style={{ height: 6, borderRadius: 4, background: 'var(--bg-elevated)', overflow: 'hidden' }}>
        <div style={{ width: `${clamped}%`, height: '100%', background: 'var(--neon-teal)' }} />
      </div>
      <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: 10, color: 'var(--text-muted)', marginTop: 4 }}>
        <span>Low: {formatInr(low, 1)}</span>
        <span>High: {formatInr(high, 1)}</span>
      </div>
    </div>
  );
}

function Stat({ label, value, highlight = false }: { label: string; value: string; highlight?: boolean }) {
  return (
    <div>
      <div style={{ fontSize: 11, color: 'var(--text-secondary)' }}>{label}</div>
      <div
        className="mono"
        style={{
          fontSize: 14,
          fontWeight: 700,
          marginTop: 2,
          color: highlight ? 'var(--neon-teal)' : '#ffffff',
        }}
      >
        {value}
      </div>
    </div>
  );
}
