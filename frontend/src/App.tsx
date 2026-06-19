import { Route, Routes } from 'react-router-dom';
import Layout from './components/Layout';
import { UserProvider } from './context/UserContext';
import DashboardPage from './pages/DashboardPage';
import ReportsPage from './pages/ReportsPage';
import TradesPage from './pages/TradesPage';

export default function App() {
  return (
    <UserProvider>
      <Routes>
        <Route element={<Layout />}>
          <Route path="/" element={<DashboardPage />} />
          <Route path="/trades" element={<TradesPage />} />
          <Route path="/reports" element={<ReportsPage />} />
        </Route>
      </Routes>
    </UserProvider>
  );
}
