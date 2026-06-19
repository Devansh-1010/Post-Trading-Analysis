import { FormEvent, useEffect, useState } from 'react';
import { createTrade, deleteTrade, getTrades, importTrades, updateTrade } from '../api/client';
import { useUser } from '../context/UserContext';
import type { Trade, TradeRequest } from '../types';

const emptyForm: TradeRequest = {
  userId: 1,
  symbol: '',
  type: 'BUY',
  quantity: 1,
  price: 0,
  timestamp: new Date().toISOString().slice(0, 19),
};

export default function TradesPage() {
  const { userId } = useUser();
  const [trades, setTrades] = useState<Trade[]>([]);
  const [form, setForm] = useState<TradeRequest>({ ...emptyForm, userId });
  const [editingId, setEditingId] = useState<number | null>(null);
  const [message, setMessage] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);

  const loadTrades = () => {
    setLoading(true);
    getTrades(userId)
      .then((page) => setTrades(page.content))
      .catch((e) => setError(e.message))
      .finally(() => setLoading(false));
  };

  useEffect(() => {
    setForm((f) => ({ ...f, userId }));
    loadTrades();
  }, [userId]);

  const onSubmit = async (e: FormEvent) => {
    e.preventDefault();
    setError(null);
    setMessage(null);
    try {
      if (editingId) {
        await updateTrade(editingId, { ...form, userId });
        setMessage('Trade updated');
      } else {
        await createTrade({ ...form, userId });
        setMessage('Trade created');
      }
      setEditingId(null);
      setForm({ ...emptyForm, userId });
      loadTrades();
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Failed to save trade');
    }
  };

  const onEdit = (trade: Trade) => {
    setEditingId(trade.id);
    setForm({
      userId: trade.userId,
      symbol: trade.symbol,
      type: trade.type,
      quantity: trade.quantity,
      price: Number(trade.price),
      timestamp: trade.timestamp.slice(0, 19),
    });
  };

  const onDelete = async (id: number) => {
    if (!confirm('Delete this trade?')) return;
    await deleteTrade(id);
    loadTrades();
  };

  const onImport = async (file: File) => {
    setError(null);
    const result = await importTrades(userId, file);
    setMessage(`Imported ${result.imported} trades (${result.failed} failed)`);
    loadTrades();
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <h2 className="text-2xl font-semibold">Trade History</h2>
        <label className="cursor-pointer rounded-md bg-indigo-600 px-4 py-2 text-sm font-medium hover:bg-indigo-500">
          Import CSV
          <input
            type="file"
            accept=".csv"
            className="hidden"
            onChange={(e) => e.target.files?.[0] && onImport(e.target.files[0])}
          />
        </label>
      </div>

      {message && <p className="text-emerald-400">{message}</p>}
      {error && <p className="text-red-400">{error}</p>}

      <form onSubmit={onSubmit} className="grid grid-cols-1 md:grid-cols-6 gap-3 rounded-xl border border-slate-800 bg-slate-900 p-4">
        <input required placeholder="Symbol" value={form.symbol} onChange={(e) => setForm({ ...form, symbol: e.target.value.toUpperCase() })} className="rounded-md bg-slate-800 border border-slate-700 px-3 py-2" />
        <select value={form.type} onChange={(e) => setForm({ ...form, type: e.target.value as 'BUY' | 'SELL' })} className="rounded-md bg-slate-800 border border-slate-700 px-3 py-2">
          <option value="BUY">BUY</option>
          <option value="SELL">SELL</option>
        </select>
        <input required type="number" min={1} placeholder="Qty" value={form.quantity} onChange={(e) => setForm({ ...form, quantity: Number(e.target.value) })} className="rounded-md bg-slate-800 border border-slate-700 px-3 py-2" />
        <input required type="number" min={0.01} step="0.01" placeholder="Price" value={form.price || ''} onChange={(e) => setForm({ ...form, price: Number(e.target.value) })} className="rounded-md bg-slate-800 border border-slate-700 px-3 py-2" />
        <input required type="datetime-local" value={form.timestamp} onChange={(e) => setForm({ ...form, timestamp: e.target.value })} className="rounded-md bg-slate-800 border border-slate-700 px-3 py-2" />
        <button type="submit" className="rounded-md bg-indigo-600 px-4 py-2 font-medium hover:bg-indigo-500">
          {editingId ? 'Update' : 'Add Trade'}
        </button>
      </form>

      {loading ? (
        <p className="text-slate-400">Loading trades...</p>
      ) : (
        <div className="overflow-x-auto rounded-xl border border-slate-800">
          <table className="w-full text-sm">
            <thead className="bg-slate-900 text-slate-400">
              <tr>
                <th className="px-4 py-3 text-left">Symbol</th>
                <th className="px-4 py-3 text-left">Type</th>
                <th className="px-4 py-3 text-left">Qty</th>
                <th className="px-4 py-3 text-left">Price</th>
                <th className="px-4 py-3 text-left">Executed</th>
                <th className="px-4 py-3 text-left">Actions</th>
              </tr>
            </thead>
            <tbody>
              {trades.map((t) => (
                <tr key={t.id} className="border-t border-slate-800">
                  <td className="px-4 py-3">{t.symbol}</td>
                  <td className={`px-4 py-3 ${t.type === 'BUY' ? 'text-emerald-400' : 'text-red-400'}`}>{t.type}</td>
                  <td className="px-4 py-3">{t.quantity}</td>
                  <td className="px-4 py-3">{t.price}</td>
                  <td className="px-4 py-3">{new Date(t.timestamp).toLocaleString()}</td>
                  <td className="px-4 py-3 space-x-2">
                    <button onClick={() => onEdit(t)} className="text-indigo-400 hover:underline">Edit</button>
                    <button onClick={() => onDelete(t.id)} className="text-red-400 hover:underline">Delete</button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}
