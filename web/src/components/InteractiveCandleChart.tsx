import { useId, useState } from 'react';
import type { Candle } from '../types/api';
import { formatInr, formatShortDate } from '../utils/format';

interface InteractiveCandleChartProps {
  symbol: string;
  candles: Candle[];
  timeframe: string;
  onTimeframeChange: (tf: string) => void;
  loading?: boolean;
}

const TIMEFRAMES = ['1D', '1W', '1M', '1Y'];

export function InteractiveCandleChart({
  symbol,
  candles,
  timeframe,
  onTimeframeChange,
  loading = false,
}: InteractiveCandleChartProps) {
  const [chartMode, setChartMode] = useState<'CANDLE' | 'AREA'>('CANDLE');
  const [hoverIndex, setHoverIndex] = useState<number | null>(null);
  const areaGradId = useId();

  const activeCandle =
    hoverIndex !== null && candles[hoverIndex]
      ? candles[hoverIndex]
      : candles[candles.length - 1];

  const w = 780;
  const h = 290;
  const priceH = 215;
  const volTop = 232;
  const volH = 50;
  const padX = 14;

  const minPrice = candles.length ? Math.min(...candles.map((c) => c.low)) : 0;
  const maxPrice = candles.length ? Math.max(...candles.map((c) => c.high)) : 1;
  const priceRange = maxPrice - minPrice || 1;
  const maxVol = candles.length ? Math.max(...candles.map((c) => c.volume), 1) : 1;

  const stepX = candles.length > 1 ? (w - padX * 2) / (candles.length - 1) : w;
  const candleWidth = Math.max(3.5, Math.min(13, (w / Math.max(candles.length, 1)) * 0.62));

  const yForPrice = (p: number) =>
    priceH - ((p - minPrice) / priceRange) * (priceH - 18) - 8;

  // Build smooth area curve
  let linePath = '';
  let areaPath = '';
  if (candles.length > 1) {
    const pts = candles.map((c, i) => ({ x: padX + i * stepX, y: yForPrice(c.close) }));
    linePath = `M ${pts[0].x} ${pts[0].y}`;
    for (let i = 0; i < pts.length - 1; i++) {
      const midX = (pts[i].x + pts[i + 1].x) / 2;
      linePath += ` C ${midX} ${pts[i].y}, ${midX} ${pts[i + 1].y}, ${pts[i + 1].x} ${pts[i + 1].y}`;
    }
    areaPath = `${linePath} L ${pts[pts.length - 1].x} ${priceH} L ${pts[0].x} ${priceH} Z`;
  }

  return (
    <div className="cyber-card">
      <div
        style={{
          display: 'flex',
          alignItems: 'center',
          justifyContent: 'space-between',
          flexWrap: 'wrap',
          gap: 12,
          marginBottom: 14,
        }}
      >
        <div>
          <span className="card-label">Trading Chart · {symbol} (NSE)</span>
          {activeCandle && (
            <div style={{ display: 'flex', alignItems: 'center', gap: 12, flexWrap: 'wrap', marginTop: 4 }}>
              <span className="mono" style={{ fontSize: 22, fontWeight: 800 }}>
                {formatInr(activeCandle.close)}
              </span>
              <span style={{ fontSize: 11, color: 'var(--text-secondary)', fontFamily: 'var(--font-mono)' }}>
                O: {formatInr(activeCandle.open)} · H: {formatInr(activeCandle.high)} · L:{' '}
                {formatInr(activeCandle.low)}
              </span>
              <span style={{ fontSize: 11, color: 'var(--text-muted)' }}>
                {formatShortDate(activeCandle.timestamp, true)}
              </span>
            </div>
          )}
        </div>

        <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
          <div className="tf-group">
            <button
              type="button"
              onClick={() => setChartMode('CANDLE')}
              className={`tf-btn ${chartMode === 'CANDLE' ? 'active' : ''}`}
            >
              Candles
            </button>
            <button
              type="button"
              onClick={() => setChartMode('AREA')}
              className={`tf-btn ${chartMode === 'AREA' ? 'active' : ''}`}
            >
              Area
            </button>
          </div>

          <div className="tf-group">
            {TIMEFRAMES.map((tf) => (
              <button
                key={tf}
                type="button"
                onClick={() => onTimeframeChange(tf)}
                className={`tf-btn ${timeframe === tf ? 'active' : ''}`}
              >
                {tf}
              </button>
            ))}
          </div>
        </div>
      </div>

      {loading || candles.length === 0 ? (
        <div
          style={{
            height: 290,
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
            color: 'var(--text-secondary)',
            fontSize: 13,
          }}
        >
          {loading ? 'Loading OHLCV market bars...' : 'No chart bars available.'}
        </div>
      ) : (
        <svg
          viewBox={`0 0 ${w} ${h}`}
          style={{ width: '100%', height: 290, display: 'block', cursor: 'crosshair' }}
          onMouseLeave={() => setHoverIndex(null)}
          onMouseMove={(e) => {
            const rect = e.currentTarget.getBoundingClientRect();
            const relX = (e.clientX - rect.left) / rect.width;
            const idx = Math.min(candles.length - 1, Math.max(0, Math.round(relX * (candles.length - 1))));
            setHoverIndex(idx);
          }}
        >
          <defs>
            <linearGradient id={areaGradId} x1="0" y1="0" x2="0" y2="1">
              <stop offset="0%" stopColor="#00f5a0" stopOpacity="0.32" />
              <stop offset="100%" stopColor="#00f5a0" stopOpacity="0" />
            </linearGradient>
          </defs>

          {[0.2, 0.45, 0.7, 0.95].map((pct) => {
            const y = priceH * pct;
            const labelPrice = maxPrice - pct * priceRange;
            return (
              <g key={pct}>
                <line x1={0} y1={y} x2={w} y2={y} stroke="#1d263b" strokeDasharray="3 4" strokeWidth="1" />
                <text
                  x={w - 4}
                  y={y - 4}
                  textAnchor="end"
                  fill="#55657e"
                  fontSize="10"
                  fontFamily="JetBrains Mono, monospace"
                >
                  {formatInr(labelPrice, 0)}
                </text>
              </g>
            );
          })}

          {chartMode === 'AREA' ? (
            <>
              <path d={areaPath} fill={`url(#${areaGradId})`} />
              <path d={linePath} fill="none" stroke="#00f5a0" strokeWidth="2.2" strokeLinecap="round" />
            </>
          ) : (
            candles.map((c, idx) => {
              const x = padX + idx * stepX;
              const isUp = c.close >= c.open;
              const color = isUp ? '#00f5a0' : '#ff4961';
              const yHigh = yForPrice(c.high);
              const yLow = yForPrice(c.low);
              const yOpen = yForPrice(c.open);
              const yClose = yForPrice(c.close);
              const bodyTop = Math.min(yOpen, yClose);
              const bodyH = Math.max(Math.abs(yClose - yOpen), 2.5);

              return (
                <g key={c.timestamp}>
                  <line x1={x} y1={yHigh} x2={x} y2={yLow} stroke={color} strokeWidth="1.5" />
                  <rect
                    x={x - candleWidth / 2}
                    y={bodyTop}
                    width={candleWidth}
                    height={bodyH}
                    rx="1.5"
                    fill={color}
                  />
                </g>
              );
            })
          )}

          {/* Volume bars */}
          {candles.map((c, idx) => {
            const x = padX + idx * stepX;
            const isUp = c.close >= c.open;
            const barH = (c.volume / maxVol) * volH;
            return (
              <rect
                key={`v-${c.timestamp}`}
                x={x - candleWidth / 2}
                y={volTop + (volH - barH)}
                width={candleWidth}
                height={barH}
                rx="1"
                fill={isUp ? 'rgba(0, 245, 160, 0.35)' : 'rgba(255, 73, 97, 0.35)'}
              />
            );
          })}

          {hoverIndex !== null && candles[hoverIndex] && (
            <g>
              <line
                x1={padX + hoverIndex * stepX}
                y1={0}
                x2={padX + hoverIndex * stepX}
                y2={h}
                stroke="rgba(255,255,255,0.35)"
                strokeDasharray="3 3"
              />
              <circle
                cx={padX + hoverIndex * stepX}
                cy={yForPrice(candles[hoverIndex].close)}
                r="4.5"
                fill="#ffffff"
                stroke="#00f5a0"
                strokeWidth="2"
              />
            </g>
          )}
        </svg>
      )}
    </div>
  );
}
