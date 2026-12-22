import { Check, Shield, Sparkles, TrendingUp } from 'lucide-react';
import type { WakeUpProgress } from '../api/client';

interface StartupLoadingViewProps {
  wakeStatus: WakeUpProgress | null;
}

export function StartupLoadingView({ wakeStatus }: StartupLoadingViewProps) {
  const elapsed = wakeStatus?.elapsedSec ?? 0;

  let headline = 'Initializing Trading Terminal';
  if (elapsed >= 20) {
    headline = 'Warming Up Quant Scanner & Portfolio Feed';
  } else if (elapsed >= 4) {
    headline = 'Waking Cloud Market & Risk Engine';
  }

  // Smooth asymptotic progress curve (reaches ~92% around 50s while waiting)
  const progressPct = Math.min(92, Math.max(14, Math.round(100 * (1 - Math.exp(-elapsed / 22)))));
  const mins = String(Math.floor(elapsed / 60)).padStart(2, '0');
  const secs = String(elapsed % 60).padStart(2, '0');

  const stages = [
    { label: 'Market Data Feed', done: elapsed >= 6, active: elapsed < 6 },
    { label: 'Deterministic Risk Guard', done: elapsed >= 14, active: elapsed >= 6 && elapsed < 14 },
    { label: '35+ NSE Equity Universe', done: false, active: elapsed >= 14 },
  ];

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 18 }}>
      {/* Hero Warmup Status Card */}
      <div
        className="cyber-card"
        style={{
          padding: '28px 24px',
          background:
            'radial-gradient(circle at 50% 0%, rgba(0, 245, 160, 0.08), transparent 65%), var(--bg-card)',
          display: 'flex',
          flexDirection: 'column',
          alignItems: 'center',
          textAlign: 'center',
          gap: 16,
        }}
      >
        {/* Glowing Orbital Loader */}
        <div
          style={{
            position: 'relative',
            width: 68,
            height: 68,
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
          }}
        >
          <svg
            width="68"
            height="68"
            viewBox="0 0 68 68"
            className="spin-slow"
            style={{ position: 'absolute', inset: 0 }}
          >
            <circle
              cx="34"
              cy="34"
              r="30"
              fill="none"
              stroke="rgba(0, 245, 160, 0.14)"
              strokeWidth="2.5"
            />
            <circle
              cx="34"
              cy="34"
              r="30"
              fill="none"
              stroke="#00f5a0"
              strokeWidth="2.5"
              strokeDasharray="48 145"
              strokeLinecap="round"
            />
          </svg>
          <div
            style={{
              width: 44,
              height: 44,
              borderRadius: '50%',
              background: 'var(--neon-teal-dim)',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
              color: 'var(--neon-teal)',
            }}
          >
            <TrendingUp size={20} />
          </div>
        </div>

        <div style={{ display: 'flex', flexDirection: 'column', gap: 6, maxWidth: 480 }}>
          <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'center', gap: 8 }}>
            <h2 style={{ fontSize: 18, fontWeight: 800, letterSpacing: '-0.2px' }}>{headline}</h2>
            {elapsed > 0 && (
              <span className="pill pill-green" style={{ fontSize: 11 }}>
                {mins}:{secs}
              </span>
            )}
          </div>
          <p style={{ fontSize: 13, color: 'var(--text-secondary)', lineHeight: 1.55 }}>
            Establishing a secure session with your trading engine. Cold cloud startups usually take
            20–50 seconds — your portfolio and live signals will appear automatically.
          </p>
        </div>

        {/* Progress Bar */}
        <div style={{ width: '100%', maxWidth: 420 }}>
          <div
            style={{
              height: 6,
              borderRadius: 999,
              background: 'var(--bg-canvas)',
              border: '1px solid var(--border-subtle)',
              overflow: 'hidden',
            }}
          >
            <div
              style={{
                width: `${progressPct}%`,
                height: '100%',
                borderRadius: 999,
                background: 'linear-gradient(90deg, #00d2ff, #00f5a0)',
                transition: 'width 0.9s ease',
              }}
            />
          </div>
        </div>

        {/* Staged Readiness Pills */}
        <div style={{ display: 'flex', flexWrap: 'wrap', justifyContent: 'center', gap: 10 }}>
          {stages.map((stage) => (
            <div
              key={stage.label}
              style={{
                display: 'inline-flex',
                alignItems: 'center',
                gap: 6,
                padding: '6px 11px',
                borderRadius: 999,
                fontSize: 11,
                fontWeight: 600,
                background: stage.done
                  ? 'var(--neon-teal-dim)'
                  : stage.active
                  ? 'var(--neon-cyan-dim)'
                  : 'var(--bg-elevated)',
                border: `1px solid ${
                  stage.done
                    ? 'rgba(0,245,160,0.35)'
                    : stage.active
                    ? 'rgba(0,210,255,0.35)'
                    : 'var(--border-subtle)'
                }`,
                color: stage.done
                  ? 'var(--neon-teal)'
                  : stage.active
                  ? 'var(--neon-cyan)'
                  : 'var(--text-muted)',
              }}
            >
              {stage.done ? (
                <Check size={12} />
              ) : stage.active ? (
                <Sparkles size={12} className="radar-pulse" />
              ) : (
                <Shield size={12} />
              )}
              <span>{stage.label}</span>
            </div>
          ))}
        </div>
      </div>

      {/* Dashboard Bento Shimmer Preview */}
      <div className="kpi-grid">
        {[0, 1, 2, 3].map((idx) => (
          <div
            key={idx}
            className="cyber-card"
            style={{ display: 'flex', flexDirection: 'column', gap: 14, opacity: 0.75 }}
          >
            <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
              <div className="skeleton-line" style={{ width: 28, height: 28, borderRadius: 8 }} />
              <div className="skeleton-line" style={{ width: '52%', height: 12 }} />
            </div>
            <div className="skeleton-line" style={{ width: '68%', height: 26 }} />
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
              <div className="skeleton-line" style={{ width: 54, height: 18 }} />
              <div className="skeleton-line" style={{ width: 80, height: 22 }} />
            </div>
          </div>
        ))}
      </div>

      <div className="dashboard-mid-grid">
        <div className="cyber-card" style={{ height: 250, opacity: 0.7, display: 'flex', flexDirection: 'column', gap: 14 }}>
          <div style={{ display: 'flex', justifyContent: 'space-between' }}>
            <div className="skeleton-line" style={{ width: 160, height: 14 }} />
            <div className="skeleton-line" style={{ width: 180, height: 24 }} />
          </div>
          <div className="skeleton-line" style={{ flex: 1, width: '100%' }} />
        </div>
        <div className="cyber-card" style={{ height: 250, opacity: 0.7, display: 'flex', flexDirection: 'column', gap: 14 }}>
          <div className="skeleton-line" style={{ width: 140, height: 14 }} />
          <div style={{ display: 'flex', alignItems: 'center', gap: 18, flex: 1 }}>
            <div className="skeleton-line" style={{ width: 120, height: 120, borderRadius: '50%' }} />
            <div style={{ flex: 1, display: 'flex', flexDirection: 'column', gap: 10 }}>
              <div className="skeleton-line" style={{ width: '90%', height: 12 }} />
              <div className="skeleton-line" style={{ width: '75%', height: 12 }} />
              <div className="skeleton-line" style={{ width: '82%', height: 12 }} />
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
