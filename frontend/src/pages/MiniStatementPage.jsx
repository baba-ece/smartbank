import React, { useEffect, useState } from 'react';
import { FileText, Printer } from 'lucide-react';
import AppLayout from '../components/AppLayout';
import apiClient, { extractError } from '../api/client';
import { formatCurrency, formatDateTime } from '../utils/format';

export default function MiniStatementPage() {
  const [txns, setTxns] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    apiClient.get('/transactions/mini-statement')
      .then((res) => setTxns(res.data.data || []))
      .catch((err) => setError(extractError(err, 'Failed to fetch mini statement')))
      .finally(() => setLoading(false));
  }, []);

  return (
    <AppLayout>
      <div className="space-y-6">
        <div className="flex flex-wrap items-center justify-between gap-4">
          <div className="flex items-center gap-3">
            <div className="rounded-xl bg-sky-50 p-2.5 text-sky-700 dark:bg-sky-500/15 dark:text-sky-300">
              <FileText className="h-6 w-6" />
            </div>
            <div>
              <h1 className="text-2xl font-extrabold text-slate-900 dark:text-white">Mini Statement</h1>
              <p className="text-xs text-slate-500 dark:text-slate-400">Latest 10 verified transactions on your SmartBank account</p>
            </div>
          </div>
          <button onClick={() => window.print()} className="btn-secondary">
            <Printer className="h-4 w-4" /> Print Statement
          </button>
        </div>

        {error && <div className="card border-rose-200 bg-rose-50 text-sm text-rose-700 dark:border-rose-500/30 dark:bg-rose-500/15 dark:text-rose-300">{error}</div>}

        <div className="card overflow-x-auto p-0">
          <table className="w-full text-left text-sm">
            <thead className="bg-slate-50 text-xs uppercase text-slate-500 border-b border-slate-200 dark:bg-slate-800/80 dark:text-slate-400 dark:border-slate-700">
              <tr>
                <th className="px-5 py-3.5">Date & Time</th>
                <th className="px-5 py-3.5">Transaction ID</th>
                <th className="px-5 py-3.5">Type</th>
                <th className="px-5 py-3.5">Dr / Cr</th>
                <th className="px-5 py-3.5 text-right">Amount</th>
                <th className="px-5 py-3.5 text-right">Balance After</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
              {loading ? (
                <tr><td colSpan={6} className="px-5 py-10 text-center text-slate-400 dark:text-slate-500">Loading mini statement...</td></tr>
              ) : txns.length === 0 ? (
                <tr><td colSpan={6} className="px-5 py-10 text-center text-slate-400 dark:text-slate-500">No recent transactions.</td></tr>
              ) : txns.map((t) => (
                <tr key={t.id} className="hover:bg-slate-50/70 dark:hover:bg-slate-800/50">
                  <td className="px-5 py-3.5 text-xs text-slate-600 dark:text-slate-400">{formatDateTime(t.createdAt)}</td>
                  <td className="px-5 py-3.5 font-mono text-xs font-semibold text-slate-900 dark:text-slate-100">{t.transactionRef}</td>
                  <td className="px-5 py-3.5 text-xs font-medium text-slate-700 dark:text-slate-300">{t.transactionType}</td>
                  <td className="px-5 py-3.5">
                    <span className={`rounded-full px-2.5 py-0.5 text-[11px] font-bold ${
                      t.direction === 'CREDIT' ? 'bg-emerald-50 text-emerald-700 dark:bg-emerald-500/15 dark:text-emerald-300' : 'bg-rose-50 text-rose-700 dark:bg-rose-500/15 dark:text-rose-300'
                    }`}>
                      {t.direction}
                    </span>
                  </td>
                  <td className={`px-5 py-3.5 text-right font-bold ${t.direction === 'CREDIT' ? 'text-emerald-700 dark:text-emerald-400' : 'text-rose-700 dark:text-rose-400'}`}>
                    {t.direction === 'CREDIT' ? '+' : '-'}{formatCurrency(t.amount)}
                  </td>
                  <td className="px-5 py-3.5 text-right font-semibold text-slate-900 dark:text-slate-100">{formatCurrency(t.balanceAfter)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </AppLayout>
  );
}
