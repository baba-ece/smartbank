import React, { useEffect, useState, useCallback } from 'react';
import { Activity, ShieldAlert } from 'lucide-react';
import AppLayout from '../components/AppLayout';
import apiClient, { extractError } from '../api/client';
import { formatCurrency, formatDateTime, statusBadgeClass } from '../utils/format';

export default function AdminTransactionsPage() {
  const [tab, setTab] = useState('transactions');
  const [suspiciousOnly, setSuspiciousOnly] = useState(false);
  const [type, setType] = useState('');
  const [query, setQuery] = useState('');
  const [txns, setTxns] = useState({ content: [], totalElements: 0 });
  const [logs, setLogs] = useState({ content: [] });
  const [error, setError] = useState('');

  const loadTransactions = useCallback(() => {
    apiClient.get('/admin/transactions', {
      params: { suspiciousOnly, type: type || undefined, query: query || undefined, page: 0, size: 25 }
    })
      .then((res) => setTxns(res.data.data))
      .catch((err) => setError(extractError(err, 'Failed to load transactions')));
  }, [suspiciousOnly, type, query]);

  const loadAuditLogs = useCallback(() => {
    apiClient.get('/admin/audit-logs', { params: { page: 0, size: 25 } })
      .then((res) => setLogs(res.data.data))
      .catch((err) => setError(extractError(err, 'Failed to load audit logs')));
  }, []);

  useEffect(() => {
    if (tab === 'transactions') loadTransactions();
    else loadAuditLogs();
  }, [tab, loadTransactions, loadAuditLogs]);

  return (
    <AppLayout>
      <div className="space-y-6">
        <div className="flex flex-wrap items-center justify-between gap-4">
          <div className="flex items-center gap-3">
            <div className="rounded-xl bg-indigo-50 p-2.5 text-indigo-600 dark:bg-indigo-500/15 dark:text-indigo-300"><Activity className="h-5 w-5" /></div>
            <div>
              <h1 className="text-2xl font-extrabold text-slate-900 dark:text-white">Transaction & Audit Monitoring</h1>
              <p className="text-xs text-slate-500 dark:text-slate-400">Monitor suspicious patterns and security audit events</p>
            </div>
          </div>

          <div className="flex gap-2">
            <button onClick={() => setTab('transactions')} className={tab === 'transactions' ? 'btn-primary' : 'btn-secondary'}>
              Transactions
            </button>
            <button onClick={() => setTab('audit')} className={tab === 'audit' ? 'btn-primary' : 'btn-secondary'}>
              Audit Logs
            </button>
          </div>
        </div>

        {error && <div className="card border-rose-200 bg-rose-50 text-sm text-rose-700 dark:border-rose-500/30 dark:bg-rose-500/15 dark:text-rose-300">{error}</div>}

        {tab === 'transactions' ? (
          <>
            <div className="card flex flex-wrap items-center gap-3">
              <input
                value={query}
                onChange={(e) => setQuery(e.target.value)}
                className="input-field max-w-xs"
                placeholder="Search Txn Ref or Account No"
              />
              <select value={type} onChange={(e) => setType(e.target.value)} className="input-field max-w-xs">
                <option value="">All Types</option>
                <option value="DEPOSIT">Deposit</option>
                <option value="WITHDRAWAL">Withdrawal</option>
                <option value="TRANSFER_OUT">Transfer Out</option>
                <option value="TRANSFER_IN">Transfer In</option>
              </select>
              <label className="inline-flex items-center gap-2 text-xs font-semibold text-rose-700 dark:text-rose-400 cursor-pointer">
                <input type="checkbox" checked={suspiciousOnly} onChange={(e) => setSuspiciousOnly(e.target.checked)} />
                <ShieldAlert className="h-4 w-4" /> Suspicious Only
              </label>
            </div>

            <div className="card overflow-x-auto p-0">
              <table className="w-full text-left text-sm">
                <thead className="bg-slate-50 text-xs uppercase text-slate-500 border-b border-slate-200 dark:bg-slate-800/80 dark:text-slate-400 dark:border-slate-700">
                  <tr>
                    <th className="px-4 py-3.5">Date</th>
                    <th className="px-4 py-3.5">Ref</th>
                    <th className="px-4 py-3.5">Customer / Acct</th>
                    <th className="px-4 py-3.5">Type</th>
                    <th className="px-4 py-3.5 text-right">Amount</th>
                    <th className="px-4 py-3.5">Risk Flag</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
                  {txns.content.map((t) => (
                    <tr key={t.id} className="hover:bg-slate-50/70 dark:hover:bg-slate-800/50">
                      <td className="px-4 py-3 text-xs text-slate-600 dark:text-slate-400">{formatDateTime(t.createdAt)}</td>
                      <td className="px-4 py-3 font-mono text-xs font-semibold dark:text-slate-100">{t.transactionRef}</td>
                      <td className="px-4 py-3 text-xs">
                        <p className="font-semibold text-slate-900 dark:text-slate-100">{t.customerName}</p>
                        <p className="font-mono text-slate-500 dark:text-slate-400">{t.accountNumber}</p>
                      </td>
                      <td className="px-4 py-3 text-xs font-medium dark:text-slate-300">{t.transactionType} ({t.channel})</td>
                      <td className="px-4 py-3 text-right font-bold dark:text-slate-100">{formatCurrency(t.amount)}</td>
                      <td className="px-4 py-3">
                        {t.flaggedSuspicious ? (
                          <span className="rounded-full bg-rose-100 px-2.5 py-0.5 text-[10px] font-bold text-rose-700 dark:bg-rose-500/20 dark:text-rose-300">SUSPICIOUS</span>
                        ) : (
                          <span className={`rounded-full border px-2 py-0.5 text-[10px] font-bold ${statusBadgeClass(t.status)}`}>NORMAL</span>
                        )}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </>
        ) : (
          <div className="card overflow-x-auto p-0">
            <table className="w-full text-left text-sm">
              <thead className="bg-slate-50 text-xs uppercase text-slate-500 border-b border-slate-200 dark:bg-slate-800/80 dark:text-slate-400 dark:border-slate-700">
                <tr>
                  <th className="px-4 py-3.5">Timestamp</th>
                  <th className="px-4 py-3.5">Actor</th>
                  <th className="px-4 py-3.5">Action</th>
                  <th className="px-4 py-3.5">Resource</th>
                  <th className="px-4 py-3.5">Details</th>
                  <th className="px-4 py-3.5">Status</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
                {logs.content.map((l) => (
                  <tr key={l.id} className="hover:bg-slate-50/70 dark:hover:bg-slate-800/50 text-xs">
                    <td className="px-4 py-3 text-slate-600 dark:text-slate-400">{formatDateTime(l.createdAt)}</td>
                    <td className="px-4 py-3 font-semibold dark:text-slate-100">{l.actorIdentifier} ({l.actorRole})</td>
                    <td className="px-4 py-3 font-mono font-bold text-bank-blue dark:text-blue-300">{l.action}</td>
                    <td className="px-4 py-3 dark:text-slate-300">{l.resourceType}: {l.resourceId}</td>
                    <td className="px-4 py-3 text-slate-600 dark:text-slate-400">{l.details}</td>
                    <td className="px-4 py-3">
                      <span className={`rounded-full border px-2 py-0.5 text-[10px] font-bold ${statusBadgeClass(l.status)}`}>{l.status}</span>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </AppLayout>
  );
}
