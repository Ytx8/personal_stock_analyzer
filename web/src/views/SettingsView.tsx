import { useState } from 'react';
import { KeyRound, Save, Server, Sliders } from 'lucide-react';
import type { UserRiskSettings } from '../types/api';
import {
  DEFAULT_RENDER_URL,
  getApiKey,
  getConfiguredBaseUrl,
  setApiKey,
  setConfiguredBaseUrl,
} from '../api/client';

interface SettingsViewProps {
  riskSettings: UserRiskSettings;
  portfolioCapital: number;
  onUpdateCapital: (capital: number) => Promise<void>;
  onUpdateRisk: (settings: UserRiskSettings) => Promise<void>;
  onConnectionSaved: () => void;
}

export function SettingsView({
  riskSettings,
  portfolioCapital,
  onUpdateCapital,
  onUpdateRisk,
  onConnectionSaved,
}: SettingsViewProps) {
  const [backendUrl, setBackendUrl] = useState(getConfiguredBaseUrl() || DEFAULT_RENDER_URL);
  const [secretKey, setSecretKey] = useState(getApiKey());
  const [capitalInput, setCapitalInput] = useState(String(portfolioCapital));
  const [maxRiskPct, setMaxRiskPct] = useState(String((riskSettings.maxRiskPerTradePct * 100).toFixed(2)));
  const [maxAllocPct, setMaxAllocPct] = useState(String((riskSettings.maxCapitalPerTradePct * 100).toFixed(0)));
  const [minRR, setMinRR] = useState(String(riskSettings.minRiskRewardRatio));
  const [maxPositions, setMaxPositions] = useState(String(riskSettings.maxOpenPositions));
  const [saving, setSaving] = useState(false);

  return (
    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(340px, 1fr))', gap: 16 }}>
      {/* Connection & Security */}
      <div className="cyber-card" style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
          <Server size={16} color="#00f5a0" />
          <span className="card-label">Cloud Backend Connection</span>
        </div>

        <div>
          <label style={{ fontSize: 12, color: 'var(--text-secondary)', display: 'block', marginBottom: 6 }}>
            Backend Base URL (Render or Local Ktor Server)
          </label>
          <input
            className="cyber-input"
            value={backendUrl}
            onChange={(e) => setBackendUrl(e.target.value)}
            placeholder={DEFAULT_RENDER_URL}
          />
        </div>

        <div>
          <label style={{ fontSize: 12, color: 'var(--text-secondary)', display: 'block', marginBottom: 6 }}>
            <KeyRound size={12} style={{ verticalAlign: 'middle', marginRight: 4 }} />
            Optional API Key (`X-API-KEY` header)
          </label>
          <input
            className="cyber-input"
            type="password"
            value={secretKey}
            onChange={(e) => setSecretKey(e.target.value)}
            placeholder="Leave blank if not enabled on backend"
          />
        </div>

        <div style={{ display: 'flex', gap: 8 }}>
          <button
            type="button"
            className="btn-primary"
            onClick={() => {
              setConfiguredBaseUrl(backendUrl);
              setApiKey(secretKey);
              onConnectionSaved();
            }}
          >
            <Save size={14} /> Save & Reconnect
          </button>
          <button
            type="button"
            className="btn-ghost"
            onClick={() => {
              setBackendUrl(DEFAULT_RENDER_URL);
              setConfiguredBaseUrl(DEFAULT_RENDER_URL);
              onConnectionSaved();
            }}
          >
            Use Render Cloud
          </button>
        </div>
      </div>

      {/* Capital & Deterministic Risk Rules */}
      <div className="cyber-card" style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
          <Sliders size={16} color="#00d2ff" />
          <span className="card-label">Portfolio Capital & Risk Engine Boundaries</span>
        </div>

        <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end' }}>
          <div style={{ flex: 1 }}>
            <label style={{ fontSize: 12, color: 'var(--text-secondary)', display: 'block', marginBottom: 6 }}>
              Paper Portfolio Capital (₹ INR)
            </label>
            <input
              className="cyber-input mono"
              type="number"
              value={capitalInput}
              onChange={(e) => setCapitalInput(e.target.value)}
            />
          </div>
          <button
            type="button"
            className="btn-primary"
            disabled={saving}
            onClick={async () => {
              const num = Number(capitalInput);
              if (!Number.isFinite(num) || num <= 0) return;
              setSaving(true);
              try {
                await onUpdateCapital(num);
              } finally {
                setSaving(false);
              }
            }}
          >
            Update Capital
          </button>
        </div>

        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(2, 1fr)', gap: 10 }}>
          <div>
            <label style={{ fontSize: 11, color: 'var(--text-secondary)' }}>Max Risk / Trade (%)</label>
            <input className="cyber-input mono" value={maxRiskPct} onChange={(e) => setMaxRiskPct(e.target.value)} />
          </div>
          <div>
            <label style={{ fontSize: 11, color: 'var(--text-secondary)' }}>Max Allocation / Stock (%)</label>
            <input className="cyber-input mono" value={maxAllocPct} onChange={(e) => setMaxAllocPct(e.target.value)} />
          </div>
          <div>
            <label style={{ fontSize: 11, color: 'var(--text-secondary)' }}>Min Risk:Reward Ratio</label>
            <input className="cyber-input mono" value={minRR} onChange={(e) => setMinRR(e.target.value)} />
          </div>
          <div>
            <label style={{ fontSize: 11, color: 'var(--text-secondary)' }}>Max Open Positions</label>
            <input className="cyber-input mono" value={maxPositions} onChange={(e) => setMaxPositions(e.target.value)} />
          </div>
        </div>

        <div>
          <button
            type="button"
            className="btn-ghost"
            disabled={saving}
            onClick={async () => {
              setSaving(true);
              try {
                await onUpdateRisk({
                  ...riskSettings,
                  totalCapital: Number(capitalInput) || riskSettings.totalCapital,
                  maxRiskPerTradePct: (Number(maxRiskPct) || 1.5) / 100,
                  maxCapitalPerTradePct: (Number(maxAllocPct) || 30) / 100,
                  minRiskRewardRatio: Number(minRR) || 2.0,
                  maxOpenPositions: Number(maxPositions) || 5,
                });
              } finally {
                setSaving(false);
              }
            }}
          >
            <Save size={14} /> Save Risk Guardrails
          </button>
        </div>
      </div>
    </div>
  );
}
