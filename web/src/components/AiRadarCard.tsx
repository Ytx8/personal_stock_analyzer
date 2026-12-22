import { useEffect, useState } from 'react';
import { Radar, RefreshCw } from 'lucide-react';

interface AiRadarCardProps {
  activeSignalCount: number;
  scanning: boolean;
  onScanMarket: () => void;
  onViewSignals: () => void;
}

export function AiRadarCard({
  activeSignalCount,
  scanning,
  onScanMarket,
  onViewSignals,
}: AiRadarCardProps) {
  const [secondsLeft, setSecondsLeft] = useState(1104); // 18m 24s countdown to next auto-scan

  useEffect(() => {
    const id = setInterval(() => {
      setSecondsLeft((prev) => (prev <= 1 ? 1104 : prev - 1));
    }, 1000);
    return () => clearInterval(id);
  }, []);

  const hrs = String(Math.floor(secondsLeft / 3600)).padStart(2, '0');
  const mins = String(Math.floor((secondsLeft % 3600) / 60)).padStart(2, '0');
  const secs = String(secondsLeft % 60).padStart(2, '0');

  return (
    <div className="cyber-card" style={{ display: 'flex', flexDirection: 'column', alignItems: 'center', gap: 14 }}>
      <div style={{ display: 'flex', width: '100%', justifyContent: 'space-between', alignItems: 'center' }}>
        <span className="card-label">AI Trading Signals</span>
        <span className="pill pill-green">{activeSignalCount} ACTIVE</span>
      </div>

      <div style={{ position: 'relative', width: 122, height: 122, display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
        <svg width="122" height="122" viewBox="0 0 122 122" style={{ position: 'absolute', inset: 0 }}>
          <circle cx="61" cy="61" r="56" fill="none" stroke="rgba(0,245,160,0.14)" strokeWidth="1.5" />
          <circle
            className="radar-pulse"
            cx="61"
            cy="61"
            r="41"
            fill="none"
            stroke="rgba(0,245,160,0.45)"
            strokeWidth="2"
          />
          <circle cx="61" cy="61" r="24" fill="rgba(0,245,160,0.1)" stroke="rgba(0,245,160,0.7)" strokeWidth="1.5" />
          <line x1="61" y1="5" x2="61" y2="117" stroke="rgba(0,245,160,0.16)" strokeWidth="1" />
          <line x1="5" y1="61" x2="117" y2="61" stroke="rgba(0,245,160,0.16)" strokeWidth="1" />
        </svg>
        <Radar size={24} color="#00f5a0" />
      </div>

      <div style={{ textAlign: 'center' }}>
        <div style={{ fontSize: 11, color: 'var(--text-secondary)', marginBottom: 4 }}>Next Auto-Scan</div>
        <div className="mono" style={{ fontSize: 20, fontWeight: 800, letterSpacing: 2 }}>
          {hrs} : {mins} : {secs}
        </div>
        <div style={{ fontSize: 9, color: 'var(--text-muted)', letterSpacing: 3, marginTop: 2 }}>
          HRS &nbsp; MIN &nbsp; SEC
        </div>
      </div>

      <div style={{ display: 'flex', gap: 8, width: '100%' }}>
        <button
          type="button"
          className="btn-primary"
          style={{ flex: 1 }}
          disabled={scanning}
          onClick={onScanMarket}
        >
          <RefreshCw size={14} />
          {scanning ? 'Scanning 35+ Stocks...' : 'Scan NSE Universe'}
        </button>
        <button type="button" className="btn-ghost" onClick={onViewSignals}>
          View All
        </button>
      </div>
    </div>
  );
}
