import { useId, useState } from 'react';
import { formatInr } from '../utils/format';

interface PortfolioChartProps {
  totalCapital: number;
  todayPnl: number;
}

const SERIES_BY_TF: Record<string, { points: number[]; labels: string[] }> = {
  '1H': {
    points: [0.992, 0.995, 0.993, 0.997, 0.996, 0.999, 1.0],
    labels: ['14:30', '14:40', '14:50', '15:00', '15:10', '15:20', '15:30'],
  },
  '1D': {
    points: [0.985, 0.989, 0.987, 0.993, 0.991, 0.997, 1.0],
    labels: ['09:15', '10:15', '11:15', '12:15', '13:15', '14:15', '15:30'],
  },
  '1W': {
    points: [0.955, 0.962, 0.958, 0.974, 0.981, 0.992, 1.0],
    labels: ['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Today'],
  },
  '1M': {
    points: [0.89, 0.915, 0.905, 0.938, 0.952, 0.976, 1.0],
    labels: ['Wk 1', 'Wk 2', 'Wk 3', 'Wk 4', 'Wk 5', 'Wk 6', 'Today'],
  },
  '3M': {
    points: [0.82, 0.85, 0.84, 0.89, 0.92, 0.96, 1.0],
    labels: ['Oct', 'Oct 15', 'Nov', 'Nov 15', 'Dec', 'Dec 10', 'Today'],
  },
  '1Y': {
    points: [0.71, 0.76, 0.79, 0.84, 0.88, 0.94, 1.0],
    labels: ['Jan', 'Mar', 'May', 'Jul', 'Sep', 'Nov', 'Today'],
  },
};

export function PortfolioChart({ totalCapital, todayPnl }: PortfolioChartProps) {
  const [timeframe, setTimeframe] = useState<string>('1M');
  const [hoverIdx, setHoverIdx] = useState<number | null>(null);
  const gradId = useId();

  const { points: ratios, labels } = SERIES_BY_TF[timeframe] ?? SERIES_BY_TF['1M'];
  const values = ratios.map((r) => Math.round(totalCapital * r));

  const w = 640;
  const h = 195;
  const padX = 10;
  const padTop = 26;
  const padBottom = 14;

  const minV = Math.min(...values) * 0.992;
  const maxV = Math.max(...values) * 1.005;
  const range = maxV - minV || 1;

  const coords = values.map((v, i) => {
    const x = padX + (i / (values.length - 1)) * (w - padX * 2);
    const y = h - padBottom - ((v - minV) / range) * (h - padTop - padBottom);
    return { x, y, v, label: labels[i] };
  });

  let linePath = `M ${coords[0].x} ${coords[0].y}`;
  for (let i = 0; i < coords.length - 1; i++) {
    const p0 = coords[i];
    const p1 = coords[i + 1];
    const midX = (p0.x + p1.x) / 2;
    linePath += ` C ${midX} ${p0.y}, ${midX} ${p1.y}, ${p1.x} ${p1.y}`;
  }

  const areaPath = `${linePath} L ${coords[coords.length - 1].x} ${h} L ${coords[0].x} ${h} Z`;
  const activePoint = coords[hoverIdx ?? coords.length - 1];

  return (
    <div className="cyber-card">
      <div
        style={{
          display: 'flex',
          alignItems: 'center',
          justifyContent: 'space-between',
          flexWrap: 'wrap',
          gap: 10,
          marginBottom: 14,
        }}
      >
        <div>
          <span className="card-label">Portfolio Performance</span>
          <div style={{ display: 'flex', alignItems: 'baseline', gap: 10, marginTop: 4 }}>
            <span className="mono" style={{ fontSize: 22, fontWeight: 800 }}>
              {formatInr(activePoint.v, 0)}
            </span>
            <span className={`pill ${todayPnl >= 0 ? 'pill-green' : 'pill-red'}`}>
              {activePoint.label}
            </span>
          </div>
        </div>

        <div className="tf-group">
          {Object.keys(SERIES_BY_TF).map((tf) => (
            <button
              key={tf}
              type="button"
              onClick={() => setTimeframe(tf)}
              className={`tf-btn ${tf === timeframe ? 'active' : ''}`}
            >
              {tf}
            </button>
          ))}
        </div>
      </div>

      <div style={{ position: 'relative', width: '100%' }}>
        <svg
          viewBox={`0 0 ${w} ${h}`}
          style={{ width: '100%', height: 210, display: 'block', cursor: 'crosshair' }}
          onMouseLeave={() => setHoverIdx(null)}
          onMouseMove={(e) => {
            const rect = e.currentTarget.getBoundingClientRect();
            const relX = (e.clientX - rect.left) / rect.width;
            const idx = Math.min(coords.length - 1, Math.max(0, Math.round(relX * (coords.length - 1))));
            setHoverIdx(idx);
          }}
        >
          <defs>
            <linearGradient id={gradId} x1="0" y1="0" x2="0" y2="1">
              <stop offset="0%" stopColor="#00f5a0" stopOpacity="0.35" />
              <stop offset="100%" stopColor="#00f5a0" stopOpacity="0" />
            </linearGradient>
          </defs>

          {[0.25, 0.5, 0.75].map((pct) => (
            <line
              key={pct}
              x1={0}
              y1={h * pct}
              x2={w}
              y2={h * pct}
              stroke="#1d263b"
              strokeDasharray="4 4"
              strokeWidth="1"
            />
          ))}

          <path d={areaPath} fill={`url(#${gradId})`} />
          <path d={linePath} fill="none" stroke="#00f5a0" strokeOpacity="0.28" strokeWidth="6" strokeLinecap="round" />
          <path d={linePath} fill="none" stroke="#00f5a0" strokeWidth="2.4" strokeLinecap="round" />

          <line
            x1={activePoint.x}
            y1={activePoint.y}
            x2={activePoint.x}
            y2={h}
            stroke="rgba(255,255,255,0.28)"
            strokeDasharray="3 3"
          />
          <circle cx={activePoint.x} cy={activePoint.y} r="9" fill="rgba(0, 245, 160, 0.25)" />
          <circle cx={activePoint.x} cy={activePoint.y} r="4.5" fill="#00f5a0" stroke="#07090e" strokeWidth="2" />
        </svg>

        <div
          style={{
            display: 'flex',
            justifyContent: 'space-between',
            marginTop: 6,
            padding: '0 6px',
            fontSize: 11,
            color: 'var(--text-muted)',
          }}
        >
          {labels.map((l) => (
            <span key={l}>{l}</span>
          ))}
        </div>
      </div>
    </div>
  );
}
