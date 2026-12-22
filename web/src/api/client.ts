import type {
  AiChatResponse,
  AiDailyInsight,
  BacktestReport,
  Candle,
  DashboardSummary,
  Order,
  RunBacktestRequest,
  StockDetails,
  TradingSignal,
  TriggerScanResult,
  UserRiskSettings,
  WatchlistItem,
} from '../types/api';

const STORAGE_URL_KEY = 'psa_backend_url';
const STORAGE_API_KEY = 'psa_api_key';

export const DEFAULT_RENDER_URL = 'https://personal-stock-analyzer.onrender.com';

export interface WakeUpProgress {
  targetUrl: string;
  attempt: number;
  elapsedSec: number;
}

let cachedBaseUrl: string | null = null;
let resolvingBasePromise: Promise<string> | null = null;
let activeWakePromise: Promise<void> | null = null;

export function getConfiguredBaseUrl(): string {
  const saved = localStorage.getItem(STORAGE_URL_KEY)?.trim();
  if (saved) return saved.replace(/\/+$/, '');

  const envUrl = (import.meta.env.VITE_API_BASE_URL as string | undefined)?.trim();
  if (envUrl) return envUrl.replace(/\/+$/, '');

  if (typeof window !== 'undefined' && window.location.hostname === 'localhost') {
    return ''; // Probe local Ktor server via Vite proxy once, then fall back to Render
  }
  return DEFAULT_RENDER_URL;
}

export function resetBackendResolution(): void {
  cachedBaseUrl = null;
  resolvingBasePromise = null;
  activeWakePromise = null;
}

export function setConfiguredBaseUrl(url: string): void {
  const cleaned = url.trim().replace(/\/+$/, '');
  if (!cleaned) {
    localStorage.removeItem(STORAGE_URL_KEY);
  } else {
    localStorage.setItem(STORAGE_URL_KEY, cleaned);
  }
  resetBackendResolution();
}

export function getApiKey(): string {
  return localStorage.getItem(STORAGE_API_KEY) || '';
}

export function setApiKey(key: string): void {
  if (!key.trim()) {
    localStorage.removeItem(STORAGE_API_KEY);
  } else {
    localStorage.setItem(STORAGE_API_KEY, key.trim());
  }
}

async function resolveWorkingBaseUrl(): Promise<string> {
  if (cachedBaseUrl !== null) return cachedBaseUrl;
  if (resolvingBasePromise) return resolvingBasePromise;

  resolvingBasePromise = (async () => {
    const configured = getConfiguredBaseUrl();

    // If user explicitly configured a URL or we are not on localhost, use it directly
    if (configured !== '') {
      cachedBaseUrl = configured;
      return configured;
    }

    // On localhost: do a single fast 1.5s check to see if local Ktor backend (:8085) is running.
    // If not, cache Render cloud URL so subsequent requests don't hit a dead local proxy.
    const controller = new AbortController();
    const timer = setTimeout(() => controller.abort(), 1500);
    try {
      const res = await fetch('/health', { signal: controller.signal });
      clearTimeout(timer);
      if (res.ok) {
        cachedBaseUrl = '';
        return '';
      }
    } catch {
      clearTimeout(timer);
    }

    cachedBaseUrl = DEFAULT_RENDER_URL;
    return DEFAULT_RENDER_URL;
  })();

  try {
    return await resolvingBasePromise;
  } finally {
    resolvingBasePromise = null;
  }
}

async function request<T>(path: string, init?: RequestInit): Promise<T> {
  const base = await resolveWorkingBaseUrl();
  const apiKey = getApiKey();

  const controller = new AbortController();
  // 50s timeout allows Render free-tier instances enough time to wake from sleep
  const timeoutMs = base === '' ? 15000 : 50000;
  const timeoutId = setTimeout(() => controller.abort(), timeoutMs);

  try {
    const headers: Record<string, string> = {
      'Content-Type': 'application/json',
      ...(init?.headers as Record<string, string> | undefined),
    };
    if (apiKey) {
      headers['X-API-KEY'] = apiKey;
    }

    const res = await fetch(`${base}${path}`, {
      ...init,
      headers,
      signal: controller.signal,
    });

    clearTimeout(timeoutId);

    if (!res.ok) {
      const text = await res.text().catch(() => '');
      let detail = text;
      try {
        const parsed = JSON.parse(text);
        detail = parsed.reason || parsed.error || parsed.message || text;
      } catch {
        // keep raw text
      }
      throw new Error(detail || `HTTP ${res.status}`);
    }

    return (await res.json()) as T;
  } catch (err) {
    clearTimeout(timeoutId);
    if (err instanceof DOMException && err.name === 'AbortError') {
      throw new Error('Request timed out waiting for server (if using Render free tier, please retry in a few seconds).');
    }
    throw err instanceof Error ? err : new Error(String(err));
  }
}

async function wakeUpBackendInternal(
  onProgress?: (status: WakeUpProgress) => void,
  maxWaitMs = 90000
): Promise<void> {
  const base = await resolveWorkingBaseUrl();
  const targetUrl = base || 'http://localhost:8085';
  const apiKey = getApiKey();
  const headers: Record<string, string> = apiKey ? { 'X-API-KEY': apiKey } : {};

  // Fast path: if resolveWorkingBaseUrl just proved local :8085 is healthy, do a single quick check
  const startTime = Date.now();
  let attempt = 0;

  const progressTimer = setInterval(() => {
    if (onProgress) {
      onProgress({
        targetUrl,
        attempt: Math.max(attempt, 1),
        elapsedSec: Math.floor((Date.now() - startTime) / 1000),
      });
    }
  }, 1000);

  try {
    while (Date.now() - startTime < maxWaitMs) {
      attempt += 1;
      onProgress?.({
        targetUrl,
        attempt,
        elapsedSec: Math.floor((Date.now() - startTime) / 1000),
      });

      const controller = new AbortController();
      const pingTimeout = setTimeout(() => controller.abort(), 15000);
      try {
        const res = await fetch(`${base}/health`, {
          headers,
          signal: controller.signal,
        });
        clearTimeout(pingTimeout);

        if (res.ok) {
          return;
        }
        if (res.status === 401 || res.status === 403) {
          throw new Error(`Authentication failed (HTTP ${res.status}). Check your API key in Settings.`);
        }
      } catch (err) {
        clearTimeout(pingTimeout);
        if (err instanceof Error && err.message.startsWith('Authentication failed')) {
          throw err;
        }
      }

      const remaining = maxWaitMs - (Date.now() - startTime);
      if (remaining <= 0) break;
      await new Promise((resolve) => setTimeout(resolve, Math.min(3000, remaining)));
    }

    throw new Error(
      `Backend at ${targetUrl} did not respond within ${Math.round(maxWaitMs / 1000)}s. It may still be starting up — click Retry Connection.`
    );
  } finally {
    clearInterval(progressTimer);
  }
}

export async function wakeUpBackend(
  onProgress?: (status: WakeUpProgress) => void,
  maxWaitMs = 90000
): Promise<void> {
  if (activeWakePromise) {
    return activeWakePromise;
  }
  activeWakePromise = wakeUpBackendInternal(onProgress, maxWaitMs).finally(() => {
    activeWakePromise = null;
  });
  return activeWakePromise;
}

export const api = {
  wakeUp: wakeUpBackend,

  health: () => request<{ status: string }>('/health'),

  getDashboard: () => request<DashboardSummary>('/api/v1/dashboard'),

  getSignals: () => request<TradingSignal[]>('/api/v1/signals'),

  actOnSignal: (signalId: string, action: 'APPROVE' | 'REJECT') =>
    request<{ status: string; message?: string; reason?: string }>('/api/v1/signals/action', {
      method: 'POST',
      body: JSON.stringify({ signalId, action }),
    }),

  triggerScan: () =>
    request<TriggerScanResult>('/api/v1/intelligence/trigger-scan', {
      method: 'POST',
    }),

  getWatchlist: () => request<WatchlistItem[]>('/api/v1/watchlist'),

  addToWatchlist: (symbol: string, notes?: string) =>
    request<WatchlistItem[]>('/api/v1/watchlist', {
      method: 'POST',
      body: JSON.stringify({ symbol, notes }),
    }),

  removeFromWatchlist: (symbol: string) =>
    request<{ status: string; symbol: string }>(`/api/v1/watchlist/${encodeURIComponent(symbol)}`, {
      method: 'DELETE',
    }),

  getStockDetails: (symbol: string) =>
    request<StockDetails>(`/api/v1/stocks/${encodeURIComponent(symbol)}`),

  getCandles: (symbol: string, timeframe = '1M') =>
    request<Candle[]>(
      `/api/v1/stocks/${encodeURIComponent(symbol)}/candles?timeframe=${encodeURIComponent(timeframe)}`
    ),

  runBacktest: (body: RunBacktestRequest) =>
    request<BacktestReport>('/api/v1/backtest/run', {
      method: 'POST',
      body: JSON.stringify(body),
    }),

  askAi: (query: string, contextSymbol?: string | null) =>
    request<AiChatResponse>('/api/v1/ai/chat', {
      method: 'POST',
      body: JSON.stringify({ query, contextSymbol: contextSymbol ?? null }),
    }),

  getAiInsights: () => request<AiDailyInsight>('/api/v1/ai/insights'),

  toggleKillSwitch: (activate: boolean) =>
    request<{ status: string; emergencyKillSwitch: boolean; message: string }>(
      '/api/v1/risk/kill-switch',
      {
        method: 'POST',
        body: JSON.stringify({ activate }),
      }
    ),

  updateRiskSettings: (settings: UserRiskSettings) =>
    request<UserRiskSettings>('/api/v1/risk/settings', {
      method: 'POST',
      body: JSON.stringify(settings),
    }),

  updateCapital: (capital: number) =>
    request<{ status: string; totalCapital: number }>('/api/v1/portfolio/capital', {
      method: 'POST',
      body: JSON.stringify({ capital }),
    }),

  getOrders: () => request<Order[]>('/api/v1/orders'),
};
