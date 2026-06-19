import { useEffect, useState } from 'react';
import {
  downloadReport,
  enqueueMonthlyReport,
  generateDailyReport,
  getReportJob,
} from '../api/client';
import { useUser } from '../context/UserContext';
import type { DailyReport, ReportJob } from '../types';

export default function ReportsPage() {
  const { userId } = useUser();
  const [daily, setDaily] = useState<DailyReport | null>(null);
  const [job, setJob] = useState<ReportJob | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [polling, setPolling] = useState(false);

  useEffect(() => {
    if (!job || job.status === 'COMPLETED' || job.status === 'FAILED') {
      setPolling(false);
      return;
    }
    setPolling(true);
    const interval = setInterval(async () => {
      const updated = await getReportJob(job.jobId);
      setJob(updated);
    }, 2000);
    return () => clearInterval(interval);
  }, [job]);

  const runDaily = async () => {
    setError(null);
    try {
      const report = await generateDailyReport(userId);
      setDaily(report);
    } catch (e: unknown) {
      setError(e instanceof Error ? e.message : 'Failed to generate daily report');
    }
  };

  const runMonthly = async () => {
    setError(null);
    try {
      const newJob = await enqueueMonthlyReport(userId);
      setJob(newJob);
    } catch (e: unknown) {
      setError(e instanceof Error ? e.message : 'Failed to enqueue monthly report');
    }
  };

  const onDownload = async () => {
    if (!job) return;
    const blob = await downloadReport(job.jobId);
    const url = window.URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `monthly-report-${job.jobId}.csv`;
    a.click();
    window.URL.revokeObjectURL(url);
  };

  return (
    <div className="space-y-6">
      <h2 className="text-2xl font-semibold">Reports</h2>
      {error && <p className="text-red-400">{error}</p>}

      <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
        <section className="rounded-xl border border-slate-800 bg-slate-900 p-5 space-y-4">
          <h3 className="text-lg font-medium">Daily Performance</h3>
          <p className="text-sm text-slate-400">Generate a synchronous summary for today.</p>
          <button onClick={runDaily} className="rounded-md bg-indigo-600 px-4 py-2 text-sm font-medium hover:bg-indigo-500">
            Generate Daily Report
          </button>
          {daily && (
            <div className="rounded-lg bg-slate-800/60 p-4 text-sm space-y-1">
              <p>Date: {daily.date}</p>
              <p>Trades: {daily.tradeCount}</p>
              <p>Realized P&L: {daily.realizedPnl}</p>
              <p>Win Rate: {daily.winRate}%</p>
            </div>
          )}
        </section>

        <section className="rounded-xl border border-slate-800 bg-slate-900 p-5 space-y-4">
          <h3 className="text-lg font-medium">Monthly CSV Export</h3>
          <p className="text-sm text-slate-400">Processed asynchronously via RabbitMQ worker.</p>
          <button onClick={runMonthly} className="rounded-md bg-indigo-600 px-4 py-2 text-sm font-medium hover:bg-indigo-500">
            Generate Monthly Report
          </button>
          {job && (
            <div className="rounded-lg bg-slate-800/60 p-4 text-sm space-y-2">
              <p>Job ID: {job.jobId}</p>
              <p>Status: <span className="font-medium">{job.status}</span>{polling && ' (polling...)'}</p>
              {job.errorMessage && <p className="text-red-400">{job.errorMessage}</p>}
              {job.status === 'COMPLETED' && (
                <button onClick={onDownload} className="rounded-md bg-emerald-600 px-3 py-1.5 text-sm hover:bg-emerald-500">
                  Download CSV
                </button>
              )}
            </div>
          )}
        </section>
      </div>
    </div>
  );
}
