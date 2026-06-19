import { useEffect, useState } from 'react';
import {
  Bar,
  BarChart,
  CartesianGrid,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts';
import {
  getMonthlyReturns,
  getPerformance,
  getPositions,
  getSectorPerformance,
  getSummary,
} from '../api/client';
import { useUser } from '../context/UserContext';
import MetricCard from '../components/MetricCard';
import type { MonthlyReturn, PerformanceMetrics, PortfolioSummary, Position, SymbolPerformance } from '../types';

function formatCurrency(value: number) {
  return new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR', maximumFractionDigits: 0 }).format(value);
}

export default function DashboardPage() {
  const { userId } = useUser();
  const [summary, setSummary] = useState<PortfolioSummary | null>(null);
  const [performance, setPerformance] = useState<PerformanceMetrics | null>(null);
  const [monthly, setMonthly] = useState<MonthlyReturn[]>([]);
  const [symbols, setSymbols] = useState<SymbolPerformance[]>([]);
  const [positions, setPositions] = useState<Position[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    setLoading(true);
    setError(null);
    Promise.all([
      getSummary(userId),
      getPerformance(userId),
      getMonthlyReturns(userId),
      getSectorPerformance(userId),
      getPositions(userId),
    ])
      .then(([s, p, m, sym, pos]) => {
        setSummary(s);
        setPerformance(p);
        setMonthly(m);
        setSymbols(sym);
        setPositions(pos);
      })
      .catch((e) => setError(e.message || 'Failed to load dashboard'))
      .finally(() => setLoading(false));
  }, [userId]);

  if (loading) return <p className="text-slate-400">Loading dashboard...</p>;
  if (error) return <p className="text-red-400">{error}</p>;
  if (!summary || !performance) return null;

  return (
    <div className="space-y-8">
      <section className="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-4 gap-4">
        <MetricCard label="Total Realized P&L" value={formatCurrency(Number(summary.totalRealizedPnl))} />
        <MetricCard label="Win Rate" value={`${performance.winRate}%`} hint={`${performance.winningTrades} wins / ${performance.totalRoundTrips} round trips`} />
        <MetricCard label="Risk-Reward Ratio" value={String(performance.riskRewardRatio)} />
        <MetricCard label="Open Positions" value={String(summary.openPositions)} hint={formatCurrency(Number(summary.openPositionValue))} />
      </section>

      <section className="grid grid-cols-1 xl:grid-cols-2 gap-6">
        <div className="rounded-xl border border-slate-800 bg-slate-900 p-5">
          <h2 className="text-lg font-semibold mb-4">Monthly Returns</h2>
          <div className="h-72">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={monthly}>
                <CartesianGrid strokeDasharray="3 3" stroke="#334155" />
                <XAxis dataKey="month" stroke="#94a3b8" />
                <YAxis stroke="#94a3b8" />
                <Tooltip contentStyle={{ background: '#0f172a', border: '1px solid #334155' }} />
                <Bar dataKey="realizedPnl" fill="#6366f1" radius={[4, 4, 0, 0]} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </div>

        <div className="rounded-xl border border-slate-800 bg-slate-900 p-5">
          <h2 className="text-lg font-semibold mb-4">Symbol Performance</h2>
          <div className="overflow-x-auto">
            <table className="w-full text-sm">
              <thead>
                <tr className="text-left text-slate-400 border-b border-slate-800">
                  <th className="py-2">Symbol</th>
                  <th className="py-2">Realized P&L</th>
                  <th className="py-2">Trades</th>
                </tr>
              </thead>
              <tbody>
                {symbols.map((s) => (
                  <tr key={s.symbol} className="border-b border-slate-800/60">
                    <td className="py-2 font-medium">{s.symbol}</td>
                    <td className={`py-2 ${Number(s.realizedPnl) >= 0 ? 'text-emerald-400' : 'text-red-400'}`}>
                      {formatCurrency(Number(s.realizedPnl))}
                    </td>
                    <td className="py-2">{s.tradeCount}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      </section>

      <section className="rounded-xl border border-slate-800 bg-slate-900 p-5">
        <h2 className="text-lg font-semibold mb-4">Open Positions</h2>
        {positions.length === 0 ? (
          <p className="text-slate-400">No open positions.</p>
        ) : (
          <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
            {positions.map((p) => (
              <div key={p.id} className="rounded-lg bg-slate-800/60 p-4">
                <p className="font-semibold">{p.symbol}</p>
                <p className="text-sm text-slate-400">{p.quantity} @ {formatCurrency(Number(p.averagePrice))}</p>
                <p className="text-sm mt-1">Value: {formatCurrency(Number(p.marketValue))}</p>
              </div>
            ))}
          </div>
        )}
      </section>
    </div>
  );
}
