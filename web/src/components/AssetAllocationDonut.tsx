import type { Portfolio, Position } from '../types/api';
import { formatInr } from '../utils/format';

interface AssetAllocationDonutProps {
  portfolio: Portfolio;
  positions: Position[];
}

const SLICE_COLORS = ['#f59e0b', '#00d2ff', '#a855f7', '#00f5a0', '#64748b'];

export function AssetAllocationDonut({ portfolio, positions }: AssetAllocationDonutProps) {
  const total = Math.max(portfolio.totalCapital, 1);

  const slices: Array<{ name: string; value: number; pct: number; color: string }> = [];

  positions.slice(0, 4).forEach((pos, idx) => {
    const val = Math.max(pos.currentPrice * pos.quantity, 0);
    slices.push({
      name: pos.symbol,
      value: val,
      pct: Math.round((val / total) * 100),
      color: SLICE_COLORS[idx % SLICE_COLORS.length],
    });
  });

  const investedPct = slices.reduce((acc, s) => acc + s.pct, 0);
  const cashPct = Math.max(100 - investedPct, 0);

  if (cashPct > 0 || slices.length === 0) {
    slices.push({
      name: 'CASH (INR)',
      value: portfolio.cashBalance,
      pct: slices.length === 0 ? 100 : cashPct,
      color: '#00f5a0',
    });
  }

  const size = 136;
  const stroke = 18;
  const radius = (size - stroke) / 2;
  const circumference = 2 * Math.PI * radius;

  let accumulatedOffset = 0;

  return (
    <div className="cyber-card">
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 14 }}>
        <span className="card-label">Asset Allocation</span>
        <span style={{ fontSize: 11, color: 'var(--text-muted)' }}>{portfolio.mode} LEDGER</span>
      </div>

      <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: 18 }}>
        <div style={{ position: 'relative', width: size, height: size, flexShrink: 0 }}>
          <svg width={size} height={size} viewBox={`0 0 ${size} ${size}`}>
            <circle
              cx={size / 2}
              cy={size / 2}
              r={radius}
              fill="none"
              stroke="var(--bg-elevated)"
              strokeWidth={stroke}
            />
            {slices.map((s) => {
              const dash = Math.max((s.pct / 100) * circumference - (slices.length > 1 ? 3 : 0), 2);
              const offset = -accumulatedOffset;
              accumulatedOffset += (s.pct / 100) * circumference;
              return (
                <circle
                  key={s.name}
                  cx={size / 2}
                  cy={size / 2}
                  r={radius}
                  fill="none"
                  stroke={s.color}
                  strokeWidth={stroke}
                  strokeDasharray={`${dash} ${circumference}`}
                  strokeDashoffset={offset}
                  strokeLinecap="round"
                  transform={`rotate(-90 ${size / 2} ${size / 2})`}
                />
              );
            })}
          </svg>
          <div
            style={{
              position: 'absolute',
              inset: 0,
              display: 'flex',
              flexDirection: 'column',
              alignItems: 'center',
              justifyContent: 'center',
              textAlign: 'center',
            }}
          >
            <span style={{ fontSize: 10, color: 'var(--text-secondary)' }}>Total</span>
            <span className="mono" style={{ fontSize: 13, fontWeight: 800 }}>
              {formatInr(portfolio.totalCapital, 0)}
            </span>
          </div>
        </div>

        <div style={{ flex: 1, display: 'flex', flexDirection: 'column', gap: 8 }}>
          {slices.map((s) => (
            <div
              key={s.name}
              style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', fontSize: 12 }}
            >
              <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                <span
                  style={{
                    width: 8,
                    height: 8,
                    borderRadius: '50%',
                    background: s.color,
                    display: 'inline-block',
                  }}
                />
                <span style={{ fontWeight: 600 }}>{s.name}</span>
              </div>
              <span className="mono" style={{ color: 'var(--text-secondary)', fontWeight: 700 }}>
                {s.pct}%
              </span>
            </div>
          ))}
        </div>
      </div>
    </div>
  );
}
