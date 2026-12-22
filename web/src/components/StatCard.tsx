import type { ReactNode } from 'react';
import { MiniSparkline } from './MiniSparkline';

interface StatCardProps {
  title: string;
  value: string;
  badgeText?: string;
  isPositive?: boolean;
  accentColor: string;
  iconBg: string;
  icon: ReactNode;
  sparkline: number[];
  subLabel?: string;
}

export function StatCard({
  title,
  value,
  badgeText,
  isPositive = true,
  accentColor,
  iconBg,
  icon,
  sparkline,
  subLabel,
}: StatCardProps) {
  return (
    <div className="cyber-card interactive" style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
      <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between' }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
          <div
            style={{
              width: 30,
              height: 30,
              borderRadius: 9,
              background: iconBg,
              color: accentColor,
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
            }}
          >
            {icon}
          </div>
          <span className="card-label">{title}</span>
        </div>
        {subLabel && (
          <span style={{ fontSize: 10, color: 'var(--text-muted)', fontWeight: 600 }}>{subLabel}</span>
        )}
      </div>

      <div style={{ fontSize: 25, fontWeight: 800, letterSpacing: '-0.5px', fontFamily: 'var(--font-mono)' }}>
        {value}
      </div>

      <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginTop: 2 }}>
        {badgeText ? (
          <span className={`pill ${isPositive ? 'pill-green' : 'pill-red'}`}>{badgeText}</span>
        ) : (
          <span />
        )}
        <MiniSparkline data={sparkline} color={accentColor} width={86} height={26} />
      </div>
    </div>
  );
}
