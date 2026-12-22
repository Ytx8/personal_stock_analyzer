export interface Portfolio {
  id: string;
  mode: string;
  totalCapital: number;
  cashBalance: number;
  allocatedMargin: number;
  realizedPnl: number;
  unrealizedPnl: number;
  updatedAt?: number;
}

export interface UserRiskSettings {
  id: string;
  portfolioId: string;
  totalCapital: number;
  maxRiskPerTradePct: number;
  maxDailyLossPct: number;
  maxCapitalPerTradePct: number;
  minRiskRewardRatio: number;
  maxOpenPositions: number;
  emergencyKillSwitch: boolean;
  updatedAt?: number;
}

export interface MarketIndexQuote {
  symbol: string;
  name: string;
  currentPrice: number;
  change: number;
  changePercent: number;
  high: number;
  low: number;
}

export interface TradingSignal {
  id: string;
  symbol: string;
  strategy: 'SWING' | 'LONG_TERM' | 'INTRADAY' | string;
  direction: 'BUY' | 'SELL' | string;
  cmp: number;
  suggestedEntry: number;
  stopLoss: number;
  targetPrice: number;
  riskRewardRatio: number;
  confidenceScore: number;
  status: string;
  agentReasoning: string;
  supportingIndicators?: Record<string, string>;
  dataTimestamp: number;
  createdAt?: number;
}

export interface Position {
  id: string;
  portfolioId?: string;
  symbol: string;
  strategy: string;
  quantity: number;
  avgEntryPrice: number;
  currentPrice: number;
  unrealizedPnl: number;
  stopLoss?: number | null;
  targetPrice?: number | null;
  status: string;
  openedAt?: number;
}

export interface DashboardSummary {
  portfolio: Portfolio;
  riskSettings: UserRiskSettings;
  marketStatus: string;
  marketSentiment: string;
  indices: MarketIndexQuote[];
  activeSignalsCount: number;
  openPositionsCount: number;
  todayPnl: number;
  activeSignals: TradingSignal[];
  openPositions: Position[];
}

export interface WatchlistItem {
  id: string;
  symbol: string;
  companyName: string;
  sector?: string | null;
  cmp: number;
  change: number;
  changePercent: number;
  dayHigh: number;
  dayLow: number;
  volume: number;
  addedAt: number;
}

export interface StockDetails {
  symbol: string;
  companyName: string;
  exchange: string;
  sector?: string | null;
  industry?: string | null;
  cmp: number;
  change: number;
  changePercent: number;
  dayHigh: number;
  dayLow: number;
  yearHigh: number;
  yearLow: number;
  volume: number;
  avgVolume: number;
  peRatio: number;
  marketCapCr: number;
  roce: number;
  roe: number;
  debtToEquity: number;
  ema20: number;
  ema50: number;
  rsi14: number;
  macdStatus: string;
  summary: string;
  isWatched: boolean;
}

export interface Candle {
  timestamp: number;
  open: number;
  high: number;
  low: number;
  close: number;
  volume: number;
}

export interface BacktestTrade {
  tradeNumber: number;
  entryDate: number;
  exitDate: number;
  entryPrice: number;
  exitPrice: number;
  quantity: number;
  outcome: string;
  grossPnl: number;
  transactionCharges: number;
  netPnl: number;
  returnPct: number;
}

export interface BacktestReport {
  symbol: string;
  strategy: string;
  initialCapital: number;
  finalEquity: number;
  netProfit: number;
  roiPercent: number;
  totalTrades: number;
  winningTrades: number;
  losingTrades: number;
  winRatePercent: number;
  profitFactor: number;
  maxDrawdownPercent: number;
  maxDrawdownAmount: number;
  sharpeRatio: number;
  averageWin: number;
  averageLoss: number;
  totalChargesPaid: number;
  trades: BacktestTrade[];
}

export interface RunBacktestRequest {
  symbol: string;
  strategy: 'SWING' | 'LONG_TERM' | 'INTRADAY';
  initialCapital: number;
  timeframe: string;
}

export interface AiChatResponse {
  reply: string;
  groundedStock?: string | null;
  suggestedAction?: string | null;
  riskWarning: string;
  sources: string[];
}

export interface AiDailyInsight {
  marketRegime: string;
  marketSentiment: string;
  niftyTrend: string;
  vixLevel: number;
  sectorLeadership: string[];
  dailyKeyHighlights: string[];
  riskAdvisory: string;
}

export interface TriggerScanResult {
  status: string;
  totalScanned: number;
  newSignalsGenerated: number;
}

export interface Order {
  id: string;
  portfolioId: string;
  signalId?: string | null;
  symbol: string;
  transactionType: string;
  productType: string;
  orderType: string;
  quantity: number;
  price: number;
  status: string;
  brokerOrderId?: string | null;
  createdAt?: number;
}
