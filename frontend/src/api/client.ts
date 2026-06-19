import axios from 'axios';
import type {
  DailyReport,
  ImportResult,
  MonthlyReturn,
  PerformanceMetrics,
  PortfolioSummary,
  Position,
  ReportJob,
  SymbolPerformance,
  Trade,
  TradePage,
  TradeRequest,
} from './types';

const api = axios.create({
  baseURL: import.meta.env.VITE_API_URL || 'http://localhost:8080/api',
});

export const getSummary = (userId: number) =>
  api.get<PortfolioSummary>('/analytics/summary', { params: { userId } }).then((r) => r.data);

export const getPerformance = (userId: number) =>
  api.get<PerformanceMetrics>('/analytics/performance', { params: { userId } }).then((r) => r.data);

export const getMonthlyReturns = (userId: number) =>
  api.get<MonthlyReturn[]>('/analytics/monthly-returns', { params: { userId } }).then((r) => r.data);

export const getSectorPerformance = (userId: number) =>
  api.get<SymbolPerformance[]>('/analytics/sector-performance', { params: { userId } }).then((r) => r.data);

export const getPositions = (userId: number) =>
  api.get<Position[]>('/positions', { params: { userId } }).then((r) => r.data);

export const getTrades = (userId: number, page = 0, size = 20) =>
  api.get<TradePage>('/trades', { params: { userId, page, size } }).then((r) => r.data);

export const createTrade = (trade: TradeRequest) =>
  api.post<Trade>('/trades', trade).then((r) => r.data);

export const updateTrade = (id: number, trade: TradeRequest) =>
  api.put<Trade>(`/trades/${id}`, trade).then((r) => r.data);

export const deleteTrade = (id: number) => api.delete(`/trades/${id}`);

export const importTrades = (userId: number, file: File) => {
  const form = new FormData();
  form.append('file', file);
  return api.post<ImportResult>('/trades/import', form, { params: { userId } }).then((r) => r.data);
};

export const generateDailyReport = (userId: number) =>
  api.post<DailyReport>('/reports/daily', null, { params: { userId } }).then((r) => r.data);

export const enqueueMonthlyReport = (userId: number) =>
  api.post<ReportJob>('/reports/monthly', null, { params: { userId } }).then((r) => r.data);

export const getReportJob = (jobId: number) =>
  api.get<ReportJob>(`/reports/${jobId}`).then((r) => r.data);

export const downloadReport = (jobId: number) =>
  api.get(`/reports/${jobId}/download`, { responseType: 'blob' }).then((r) => r.data);
