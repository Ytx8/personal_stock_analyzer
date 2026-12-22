import { useEffect, useState } from 'react';
import { AlertCircle, KeyRound, Save, Server, Sliders } from 'lucide-react';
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

function parseFiniteNumber(raw: string): number | null {
  const trimmed = raw.trim();
  if (!trimmed) return null;
  const parsed = Number(trimmed);
  return Number.isFinite(parsed) ? parsed : null;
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
  const [validationError, setValidationError] = useState<string | null>(null);

  useEffect(() => {
    setCapitalInput(String(portfolioCapital));
  }, [portfolioCapital]);

  useEffect(() => {
    setMaxRiskPct(String((riskSettings.maxRiskPerTradePct * 100).toFixed(2)));
    setMaxAllocPct(String((riskSettings.maxCapitalPerTradePct * 100).toFixed(0)));
    setMinRR(String(riskSettings.minRiskRewardRatio));
    setMaxPositions(String(riskSettings.maxOpenPositions));
  }, [riskSettings]);

  function validateCapital(): number | null {
    const cap = parseFiniteNumber(capitalInput);
    if (cap === null || cap < 100 || cap > 100_000_000) {
      setValidationError('Portfolio capital must be between ₹100 and ₹10,00,00,000.');
      return null;
    }
    return cap;
  }

  function validateRiskPayload(): UserRiskSettings | null {
    const cap = validateCapital();
    if (cap === null) return null;

    const riskPct = parseFiniteNumber(maxRiskPct);
    if (riskPct === null || riskPct < 0.1 || riskPct > 25) {
      setValidationError('Max risk per trade must be between 0.1% and 25%.');
      return null;
    }

    const allocPct = parseFiniteNumber(maxAllocPct);
    if (allocPct === null || allocPct < 1 || allocPct > 100) {
      setValidationError('Max allocation per stock must be between 1% and 100%.');
      return null;
    }

    if (riskPct > allocPct) {
      setValidationError('Max risk per trade (%) cannot exceed max allocation per stock (%).');
      return null;
    }

    const rr = parseFiniteNumber(minRR);
    if (rr === null || rr < 1.0 || rr > 20.0) {
      setValidationError('Minimum Risk:Reward ratio must be between 1.0 and 20.0.');
      return null;
    }

    const positions = parseFiniteNumber(maxPositions);
    if (positions === null || !Number.isInteger(positions) || positions < 1 || positions > 50) {
      setValidationError('Max open positions must be a whole number between 1 and 50.');
      return null;
    }

    return {
      ...riskSettings,
      totalCapital: cap,
      maxRiskPerTradePct: Number((riskPct / 100).toFixed(4)),
      maxCapitalPerTradePct: Number((allocPct / 100).toFixed(4)),
      minRiskRewardRatio: Number(rr.toFixed(2)),
      maxOpenPositions: positions,
    };
  }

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

        {validationError && (
          <div
            role="alert"
            style={{
              display: 'flex',
              alignItems: 'center',
              gap: 8,
              padding: '10px 12px',
              borderRadius: 10,
              border: '1px solid rgba(255, 73, 97, 0.45)',
              background: 'var(--neon-red-dim)',
              color: 'var(--neon-red)',
              fontSize: 12,
              fontWeight: 600,
            }}
          >
            <AlertCircle size={15} style={{ flexShrink: 0 }} />
            <span>{validationError}</span>
          </div>
        )}

        <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end' }}>
          <div style={{ flex: 1 }}>
            <label style={{ fontSize: 12, color: 'var(--text-secondary)', display: 'block', marginBottom: 6 }}>
              Paper Portfolio Capital (₹ INR)
            </label>
            <input
              className="cyber-input mono"
              type="number"
              min={100}
              max={100000000}
              value={capitalInput}
              onChange={(e) => {
                setValidationError(null);
                setCapitalInput(e.target.value);
              }}
            />
          </div>
          <button
            type="button"
            className="btn-primary"
            disabled={saving}
            onClick={async () => {
              const cap = validateCapital();
              if (cap === null) return;
              setValidationError(null);
              setSaving(true);
              try {
                await onUpdateCapital(cap);
              } catch (err) {
                setValidationError(err instanceof Error ? err.message : 'Failed to update capital.');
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
            <label style={{ fontSize: 11, color: 'var(--text-secondary)' }}>Max Risk / Trade (0.1–25%)</label>
            <input
              className="cyber-input mono"
              type="number"
              step="0.1"
              min={0.1}
              max={25}
              value={maxRiskPct}
              onChange={(e) => {
                setValidationError(null);
                setMaxRiskPct(e.target.value);
              }}
            />
          </div>
          <div>
            <label style={{ fontSize: 11, color: 'var(--text-secondary)' }}>Max Allocation / Stock (1–100%)</label>
            <input
              className="cyber-input mono"
              type="number"
              step="1"
              min={1}
              max={100}
              value={maxAllocPct}
              onChange={(e) => {
                setValidationError(null);
                setMaxAllocPct(e.target.value);
              }}
            />
          </div>
          <div>
            <label style={{ fontSize: 11, color: 'var(--text-secondary)' }}>Min Risk:Reward Ratio (1.0–20)</label>
            <input
              className="cyber-input mono"
              type="number"
              step="0.1"
              min={1.0}
              max={20.0}
              value={minRR}
              onChange={(e) => {
                setValidationError(null);
                setMinRR(e.target.value);
              }}
            />
          </div>
          <div>
            <label style={{ fontSize: 11, color: 'var(--text-secondary)' }}>Max Open Positions (1–50)</label>
            <input
              className="cyber-input mono"
              type="number"
              step="1"
              min={1}
              max={50}
              value={maxPositions}
              onChange={(e) => {
                setValidationError(null);
                setMaxPositions(e.target.value);
              }}
            />
          </div>
        </div>

        <div>
          <button
            type="button"
            className="btn-ghost"
            disabled={saving}
            onClick={async () => {
              const payload = validateRiskPayload();
              if (!payload) return;
              setValidationError(null);
              setSaving(true);
              try {
                await onUpdateRisk(payload);
              } catch (err) {
                setValidationError(err instanceof Error ? err.message : 'Failed to save risk guardrails.');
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
