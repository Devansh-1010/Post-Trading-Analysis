import { NavLink, Outlet } from 'react-router-dom';
import { useUser } from '../context/UserContext';

const navClass = ({ isActive }: { isActive: boolean }) =>
  `px-3 py-2 rounded-md text-sm font-medium ${isActive ? 'bg-indigo-600 text-white' : 'text-slate-300 hover:bg-slate-800'}`;

export default function Layout() {
  const { userId, setUserId } = useUser();

  return (
    <div className="min-h-screen">
      <header className="border-b border-slate-800 bg-slate-900/80 backdrop-blur sticky top-0 z-10">
        <div className="max-w-7xl mx-auto px-4 py-4 flex flex-wrap items-center justify-between gap-4">
          <div>
            <h1 className="text-xl font-bold text-white">PostTrade Analytics</h1>
            <p className="text-sm text-slate-400">Portfolio performance & reporting</p>
          </div>
          <nav className="flex gap-2">
            <NavLink to="/" end className={navClass}>Dashboard</NavLink>
            <NavLink to="/trades" className={navClass}>Trades</NavLink>
            <NavLink to="/reports" className={navClass}>Reports</NavLink>
          </nav>
          <label className="flex items-center gap-2 text-sm text-slate-300">
            User ID
            <input
              type="number"
              min={1}
              value={userId}
              onChange={(e) => setUserId(Number(e.target.value) || 1)}
              className="w-20 rounded-md bg-slate-800 border border-slate-700 px-2 py-1"
            />
          </label>
        </div>
      </header>
      <main className="max-w-7xl mx-auto px-4 py-8">
        <Outlet />
      </main>
    </div>
  );
}
