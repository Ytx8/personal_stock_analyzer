import type { Page, Route } from '@playwright/test';

export interface MockApiOptions {
  /** Number of 503 responses before /health returns 200 OK (simulates Render cold start) */
  healthFailuresBeforeReady?: number;
  /** Force POST/DELETE watchlist mutations to fail with HTTP 500 */
  failWatchlistMutations?: boolean;
  /** Force signal APPROVE action to fail with HTTP 422 VETO */
  vetoSignalApproval?: boolean;
  /** Force POST /api/v1/risk/settings to return HTTP 400 validation error */
  riskSettingsServerError?: string;
}

const NOW = 1_766_500_000_000;

export function createInitialMockState() {
  return {
    portfolio: {
      id: 'portfolio-paper-1',
      mode: 'PAPER',
      totalCapital: 100000,
      cashBalance: 84500,
      allocatedMargin: 15500,
      realizedPnl: 1850,
      unrealizedPnl: 620,
      updatedAt: NOW,
    },
    riskSettings: {
      id: 'risk-settings-1',
      portfolioId: 'portfolio-paper-1',
      totalCapital: 100000,
      maxRiskPerTradePct: 0.015,
      maxDailyLossPct: 0.03,
      maxCapitalPerTradePct: 0.3,
      minRiskRewardRatio: 2.0,
      maxOpenPositions: 5,
      emergencyKillSwitch: false,
      updatedAt: NOW,
    },
    watchlist: [
      {
        id: 'wl-reliance',
        symbol: 'RELIANCE',
        companyName: 'Reliance Industries Ltd',
        sector: 'Energy',
        cmp: 1285.0,
        change: 13.0,
        changePercent: 1.02,
        dayHigh: 1310.0,
        dayLow: 1272.0,
        volume: 3800000,
        addedAt: NOW,
      },
      {
        id: 'wl-tcs',
        symbol: 'TCS',
        companyName: 'Tata Consultancy Services Ltd',
        sector: 'IT',
        cmp: 4120.0,
        change: 25.0,
        changePercent: 0.61,
        dayHigh: 4165.0,
        dayLow: 4095.0,
        volume: 1950000,
        addedAt: NOW,
      },
      {
        id: 'wl-infy',
        symbol: 'INFY',
        companyName: 'Infosys Ltd',
        sector: 'IT',
        cmp: 1845.0,
        change: -12.5,
        changePercent: -0.67,
        dayHigh: 1868.0,
        dayLow: 1832.0,
        volume: 2450000,
        addedAt: NOW,
      },
    ],
    signals: [
      {
        id: 'sig-reliance-001',
        symbol: 'RELIANCE',
        strategy: 'SWING',
        direction: 'BUY',
        cmp: 1285.0,
        suggestedEntry: 1285.0,
        stopLoss: 1260.0,
        targetPrice: 1345.0,
        riskRewardRatio: 2.4,
        confidenceScore: 0.82,
        status: 'ACTIVE',
        agentReasoning:
          'Bullish momentum breakout above 20 EMA on 1.8x average volume with RSI at 56.4.',
        dataTimestamp: NOW,
        createdAt: NOW,
      },
      {
        id: 'sig-tcs-002',
        symbol: 'TCS',
        strategy: 'LONG_TERM',
        direction: 'BUY',
        cmp: 4120.0,
        suggestedEntry: 4120.0,
        stopLoss: 3980.0,
        targetPrice: 4440.0,
        riskRewardRatio: 2.28,
        confidenceScore: 0.78,
        status: 'ACTIVE',
        agentReasoning: 'Strong ROCE (58.2%) and consolidating bullish trend above 50 EMA.',
        dataTimestamp: NOW,
        createdAt: NOW,
      },
    ],
    positions: [
      {
        id: 'pos-1',
        portfolioId: 'portfolio-paper-1',
        symbol: 'HDFCBANK',
        strategy: 'SWING',
        quantity: 9,
        avgEntryPrice: 1695.0,
        currentPrice: 1740.0,
        unrealizedPnl: 405.0,
        status: 'OPEN',
        openedAt: NOW,
      },
    ],
  };
}

function buildCandles(basePrice: number) {
  return Array.from({ length: 24 }, (_, idx) => {
    const wave = Math.sin(idx * 0.4) * (basePrice * 0.015);
    const open = Number((basePrice + wave).toFixed(2));
    const close = Number((open + (idx % 2 === 0 ? 8.5 : -4.2)).toFixed(2));
    const high = Number((Math.max(open, close) + 6.5).toFixed(2));
    const low = Number((Math.min(open, close) - 5.5).toFixed(2));
    return {
      timestamp: NOW - (24 - idx) * 86_400_000,
      open,
      high,
      low,
      close,
      volume: 250000 + idx * 15000,
    };
  });
}

async function fulfillJson(route: Route, status: number, body: unknown) {
  await route.fulfill({
    status,
    contentType: 'application/json',
    body: JSON.stringify(body),
  });
}

export async function installMockApi(page: Page, options: MockApiOptions = {}) {
  const state = createInitialMockState();
  let healthCalls = 0;
  const failuresBeforeReady = options.healthFailuresBeforeReady ?? 0;

  // Intercept both local Vite proxy paths (/health, /api/*) and Render fallback URL
  await page.route(
    (url) =>
      url.pathname === '/health' ||
      url.pathname.startsWith('/api/v1/'),
    async (route) => {
      const req = route.request();
      const url = new URL(req.url());
      const path = url.pathname;
      const method = req.method().toUpperCase();

      if (path === '/health') {
        healthCalls += 1;
        if (healthCalls <= failuresBeforeReady) {
          return fulfillJson(route, 503, { status: 'WARMING_UP' });
        }
        return fulfillJson(route, 200, { status: 'HEALTHY', broker: 'PaperTradingBroker' });
      }

      if (path === '/api/v1/dashboard' && method === 'GET') {
        const activeSignals = state.signals.filter((s) => s.status === 'ACTIVE');
        return fulfillJson(route, 200, {
          portfolio: state.portfolio,
          riskSettings: state.riskSettings,
          marketStatus: 'MARKET_OPEN',
          marketSentiment: 'MODERATELY_BULLISH',
          indices: [
            {
              symbol: 'NIFTY 50',
              name: 'Nifty 50 Index',
              currentPrice: 24150.2,
              change: 112.4,
              changePercent: 0.47,
              high: 24185.0,
              low: 24010.5,
            },
            {
              symbol: 'NIFTY BANK',
              name: 'Nifty Bank Index',
              currentPrice: 51820.75,
              change: 235.1,
              changePercent: 0.46,
              high: 51950.0,
              low: 51500.0,
            },
            {
              symbol: 'SENSEX',
              name: 'BSE Sensex 30',
              currentPrice: 79480.15,
              change: 340.2,
              changePercent: 0.43,
              high: 79620.0,
              low: 79100.0,
            },
          ],
          activeSignalsCount: activeSignals.length,
          openPositionsCount: state.positions.length,
          todayPnl: state.portfolio.realizedPnl + state.portfolio.unrealizedPnl,
          activeSignals,
          openPositions: state.positions,
        });
      }

      if (path === '/api/v1/watchlist' && method === 'GET') {
        return fulfillJson(route, 200, state.watchlist);
      }

      if (path === '/api/v1/watchlist' && method === 'POST') {
        if (options.failWatchlistMutations) {
          return fulfillJson(route, 500, { error: 'Simulated watchlist DB write failure' });
        }
        const payload = JSON.parse(req.postData() || '{}') as { symbol?: string };
        const sym = (payload.symbol || 'UNKNOWN').toUpperCase();
        if (state.watchlist.some((w) => w.symbol === sym)) {
          return fulfillJson(route, 409, { error: `Stock ${sym} is already on watchlist` });
        }
        state.watchlist.push({
          id: `wl-${sym.toLowerCase()}`,
          symbol: sym,
          companyName: `${sym} India Ltd`,
          sector: 'Equities',
          cmp: 950.0,
          change: 14.5,
          changePercent: 1.55,
          dayHigh: 960.0,
          dayLow: 935.5,
          volume: 1200000,
          addedAt: NOW,
        });
        return fulfillJson(route, 201, state.watchlist);
      }

      if (path.startsWith('/api/v1/watchlist/') && method === 'DELETE') {
        if (options.failWatchlistMutations) {
          return fulfillJson(route, 500, { error: 'Simulated watchlist delete failure' });
        }
        const sym = decodeURIComponent(path.replace('/api/v1/watchlist/', '')).toUpperCase();
        state.watchlist = state.watchlist.filter((w) => w.symbol !== sym);
        return fulfillJson(route, 200, { status: 'REMOVED', symbol: sym });
      }

      if (path.startsWith('/api/v1/stocks/') && path.endsWith('/candles') && method === 'GET') {
        const sym = decodeURIComponent(
          path.replace('/api/v1/stocks/', '').replace('/candles', '')
        ).toUpperCase();
        const found = state.watchlist.find((w) => w.symbol === sym);
        return fulfillJson(route, 200, buildCandles(found?.cmp ?? 1285));
      }

      if (path.startsWith('/api/v1/stocks/') && method === 'GET') {
        const sym = decodeURIComponent(path.replace('/api/v1/stocks/', '')).toUpperCase();
        const watched = state.watchlist.find((w) => w.symbol === sym);
        const cmp = watched?.cmp ?? 1285.0;
        return fulfillJson(route, 200, {
          symbol: sym,
          companyName: watched?.companyName ?? `${sym} Industries Ltd`,
          exchange: 'NSE',
          sector: watched?.sector ?? 'Energy',
          industry: 'Equities',
          cmp,
          change: watched?.change ?? 13.0,
          changePercent: watched?.changePercent ?? 1.02,
          dayHigh: cmp * 1.02,
          dayLow: cmp * 0.99,
          yearHigh: cmp * 1.25,
          yearLow: cmp * 0.8,
          volume: 4850200,
          avgVolume: 3920000,
          peRatio: 24.5,
          marketCapCr: 1720000,
          roce: 16.8,
          roe: 14.2,
          debtToEquity: 0.42,
          ema20: cmp * 0.99,
          ema50: cmp * 0.97,
          rsi14: 56.4,
          macdStatus: 'BULLISH_CROSSOVER',
          summary: `${sym} shows steady institutional accumulation above 20 EMA with healthy ROCE.`,
          isWatched: Boolean(watched),
        });
      }

      if (path === '/api/v1/signals' && method === 'GET') {
        return fulfillJson(route, 200, state.signals);
      }

      if (path === '/api/v1/signals/action' && method === 'POST') {
        const body = JSON.parse(req.postData() || '{}') as { signalId?: string; action?: string };
        const sig = state.signals.find((s) => s.id === body.signalId);
        if (!sig) {
          return fulfillJson(route, 404, { error: 'Signal not found' });
        }
        if (body.action === 'REJECT') {
          sig.status = 'REJECTED';
          return fulfillJson(route, 200, { status: 'SUCCESS', message: 'Signal marked as REJECTED' });
        }
        if (options.vetoSignalApproval) {
          return fulfillJson(route, 422, {
            status: 'VETOED',
            reason: 'VETO: Maximum simultaneous open positions limit reached.',
          });
        }
        sig.status = 'EXECUTED';
        return fulfillJson(route, 200, {
          status: 'ORDER_PLACED',
          message: `Order placed for ${sig.symbol}`,
        });
      }

      if (path === '/api/v1/intelligence/trigger-scan' && method === 'POST') {
        return fulfillJson(route, 200, {
          status: 'SCAN_COMPLETED',
          totalScanned: 35,
          newSignalsGenerated: 2,
        });
      }

      if (path === '/api/v1/risk/kill-switch' && method === 'POST') {
        const body = JSON.parse(req.postData() || '{}') as { activate?: boolean };
        const activate = Boolean(body.activate);
        state.riskSettings.emergencyKillSwitch = activate;
        return fulfillJson(route, 200, {
          status: 'UPDATED',
          emergencyKillSwitch: activate,
          message: activate
            ? 'EMERGENCY KILL SWITCH ACTIVATED! All trades blocked.'
            : 'Kill switch deactivated.',
        });
      }

      if (path === '/api/v1/risk/settings' && method === 'POST') {
        if (options.riskSettingsServerError) {
          return fulfillJson(route, 400, { error: options.riskSettingsServerError });
        }
        const updated = JSON.parse(req.postData() || '{}');
        state.riskSettings = { ...state.riskSettings, ...updated };
        return fulfillJson(route, 200, state.riskSettings);
      }

      if (path === '/api/v1/portfolio/capital' && method === 'POST') {
        const body = JSON.parse(req.postData() || '{}') as { capital?: number };
        const cap = Number(body.capital);
        state.portfolio.totalCapital = cap;
        state.portfolio.cashBalance = cap - state.portfolio.allocatedMargin;
        state.riskSettings.totalCapital = cap;
        return fulfillJson(route, 200, { status: 'UPDATED', totalCapital: cap });
      }

      if (path === '/api/v1/backtest/run' && method === 'POST') {
        const body = JSON.parse(req.postData() || '{}') as {
          symbol?: string;
          strategy?: string;
          initialCapital?: number;
        };
        const initialCapital = body.initialCapital ?? 100000;
        return fulfillJson(route, 200, {
          symbol: body.symbol ?? 'RELIANCE',
          strategy: body.strategy ?? 'SWING',
          initialCapital,
          finalEquity: initialCapital + 8450.5,
          netProfit: 8450.5,
          roiPercent: Number(((8450.5 / initialCapital) * 100).toFixed(2)),
          totalTrades: 6,
          winningTrades: 4,
          losingTrades: 2,
          winRatePercent: 66.7,
          profitFactor: 2.35,
          maxDrawdownPercent: 2.4,
          maxDrawdownAmount: 2400,
          sharpeRatio: 1.84,
          averageWin: 3100,
          averageLoss: 1975,
          totalChargesPaid: 412.25,
          trades: [
            {
              tradeNumber: 1,
              entryDate: NOW - 12 * 86_400_000,
              exitDate: NOW - 7 * 86_400_000,
              entryPrice: 1265.0,
              exitPrice: 1320.0,
              quantity: 20,
              outcome: 'TARGET_HIT',
              grossPnl: 1100.0,
              transactionCharges: 64.5,
              netPnl: 1035.5,
              returnPct: 4.35,
            },
          ],
        });
      }

      if (path === '/api/v1/ai/insights' && method === 'GET') {
        return fulfillJson(route, 200, {
          marketRegime: 'NORMAL_TRENDING',
          marketSentiment: 'MODERATELY_BULLISH',
          niftyTrend: 'Holding firmly above 20 EMA with banking leadership',
          vixLevel: 13.85,
          sectorLeadership: ['IT', 'Private Banks', 'Capital Goods'],
          dailyKeyHighlights: [
            'FII flows stabilized across Nifty 50 large-caps.',
            'India VIX remains below 15, favoring swing setups.',
          ],
          riskAdvisory: 'Enforce 1.5% max stop-loss per position and minimum 1:2 R:R.',
        });
      }

      if (path === '/api/v1/ai/chat' && method === 'POST') {
        const body = JSON.parse(req.postData() || '{}') as { query?: string };
        return fulfillJson(route, 200, {
          reply: `Comprehensive Analysis for RELIANCE based on "${body.query}": trading at ₹1,285.00 above 20 EMA with RSI 56.4.`,
          groundedStock: 'RELIANCE',
          suggestedAction: 'CONSIDER_SWING_ACCUMULATION',
          riskWarning: 'Ensure stop-loss does not exceed 1.5% of total capital.',
          sources: ['NSE India Official EOD Feed', '20/50 EMA & RSI-14 Engine'],
        });
      }

      return fulfillJson(route, 404, { error: `Unhandled mock route: ${method} ${path}` });
    }
  );

  return {
    state,
    getHealthCallCount: () => healthCalls,
  };
}
