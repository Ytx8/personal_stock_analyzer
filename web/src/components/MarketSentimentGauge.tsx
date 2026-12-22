import { useId } from 'react';

interface MarketSentimentGaugeProps {
  sentiment: string;
  vixLevel?: number;
}

export function MarketSentimentGauge({ sentiment, vixLevel }: MarketSentimentGaugeProps) {
  const gradId = useId();
  const normalized = sentiment.toUpperCase();

  let score = 68;
  let label = 'Greed';
  if (normalized.includes('EXTREME_BULLISH') || normalized.includes('STRONG_BULL')) {
    score = 84;
    label = 'Strong Greed';
  } else if (normalized.includes('MODERATELY_BULLISH') || normalized.includes('BULLISH')) {
    score = 74;
    label = 'Bullish / Greed';
  } else if (normalized.includes('BEARISH')) {
    score = 32;
    label = 'Fear';
  } else if (normalized.includes('NEUTRAL')) {
    score = 52;
    label = 'Neutral';
  }

  const radius = 84;
  const cx = 110;
  const cy = 104;
  const arcLen = Math.PI * radius;
  const filledLen = (score / 100) * arcLen;

  return (
    <div className="cyber-card">
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 8 }}>
        <span className="card-label">Market Sentiment</span>
        {vixLevel !== undefined && (
          <span className="pill pill-cyan">INDIA VIX {vixLevel.toFixed(2)}</span>
        )}
      </div>

      <div style={{ display: 'flex', flexDirection: 'column', alignItems: 'center', paddingTop: 6 }}>
        <svg width="220" height="122" viewBox="0 0 220 122">
          <defs>
            <linearGradient id={gradId} x1="0" y1="0" x2="1" y2="0">
              <stop offset="0%" stopColor="#ff4961" />
              <stop offset="48%" stopColor="#f59e0b" />
              <stop offset="100%" stopColor="#00f5a0" />
            </linearGradient>
          </defs>

          <path
            d={`M ${cx - radius} ${cy} A ${radius} ${radius} 0 0 1 ${cx + radius} ${cy}`}
            fill="none"
            stroke="var(--bg-elevated)"
            strokeWidth="14"
            strokeLinecap="round"
          />

          <path
            d={`M ${cx - radius} ${cy} A ${radius} ${radius} 0 0 1 ${cx + radius} ${cy}`}
            fill="none"
            stroke={`url(#${gradId})`}
            strokeWidth="14"
            strokeLinecap="round"
            strokeDasharray={`${filledLen} ${arcLen}`}
          />

          <text
            x={cx}
            y={cy - 22}
            textAnchor="middle"
            fill="#ffffff"
            fontSize="30"
            fontWeight="800"
            fontFamily="JetBrains Mono, monospace"
          >
            {score}
          </text>
          <text
            x={cx}
            y={cy - 2}
            textAnchor="middle"
            fill="#00f5a0"
            fontSize="12"
            fontWeight="700"
          >
            {label}
          </text>
        </svg>

        <div
          style={{
            display: 'flex',
            justifyContent: 'space-between',
            width: 185,
            fontSize: 11,
            color: 'var(--text-muted)',
            marginTop: -6,
          }}
        >
          <span>0 · Fear</span>
          <span>100 · Greed</span>
        </div>
      </div>
    </div>
  );
}
