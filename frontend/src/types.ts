export interface PortfolioSummary {
  userId: number;
  totalRealizedPnl: number;
  openPositionValue: number;
  totalTrades: number;
  openPositions: number;
}

export interface PerformanceMetrics {
  userId: number;
  winRate: number;
  averageProfit: number;
  averageLoss: number;
  riskRewardRatio: number;
  winningTrades: number;
  losingTrades: number;
  totalRoundTrips: number;
}

export interface MonthlyReturn {
  month: string;
  realizedPnl: number;
}

export interface SymbolPerformance {
  symbol: string;
  realizedPnl: number;
  tradeCount: number;
}

export interface Position {
  id: number;
  symbol: string;
  quantity: number;
  averagePrice: number;
  marketValue: number;
}

export interface Trade {
  id: number;
  userId: number;
  symbol: string;
  type: 'BUY' | 'SELL';
  quantity: number;
  price: number;
  timestamp: string;
}

export interface TradePage {
  content: Trade[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface TradeRequest {
  userId: number;
  symbol: string;
  type: 'BUY' | 'SELL';
  quantity: number;
  price: number;
  timestamp: string;
}

export interface ReportJob {
  jobId: number;
  userId: number;
  reportType: string;
  status: 'PENDING' | 'PROCESSING' | 'COMPLETED' | 'FAILED';
  downloadUrl: string | null;
  errorMessage: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface DailyReport {
  userId: number;
  date: string;
  realizedPnl: number;
  tradeCount: number;
  winRate: number;
}

export interface ImportResult {
  imported: number;
  failed: number;
  message: string;
}
