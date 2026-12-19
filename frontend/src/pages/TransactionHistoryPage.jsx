import React, { useEffect, useState, useCallback } from 'react';
import { Download, FileSpreadsheet, Search } from 'lucide-react';
import AppLayout from '../components/AppLayout';
import apiClient, { extractError } from '../api/client';
import { formatCurrency, formatDateTime, statusBadgeClass } from '../utils/format';

export default function TransactionHistoryPage() {
  const [filters, setFilters] = useState({ txnRef: '', type: '', startDate: '', endDate: '' });
  const [page, setPage] = useState(0);
  const [data, setData] = useState({ content: [], totalElements: 0, totalPages: 0 });
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const buildParams = useCallback((includePagination = true) => {
    const params = {};
    if (filters.txnRef) params.txnRef = filters.txnRef;
    if (filters.type) params.type = filters.type;
    if (filters.startDate) params.startDate = filters.startDate;
    if (filters.endDate) params.endDate = filters.endDate;
    if (includePagination) {
      params.page = page;
      params.size = 10;
    }
    return params;
  }, [filters, page]);

  const load = useCallback(() => {
    setLoading(true);
    setError('');
    apiClient.get('/transactions/history', { params: buildParams(true) })
      .then((res) => setData(res.data.data))
      .catch((err) => setError(extractError(err, 'Failed to load transaction history')))
      .finally(() => setLoading(false));
  }, [buildParams]);

  useEffect(() => { load(); }, [load]);

  const handleExport = async (format) => {
    try {
      const res = await apiClient.get(`/transactions/export/${format}`, {
        params: buildParams(false),
        responseType: 'blob'
      });
      const blob = new Blob([res.data], { type: format === 'pdf' ? 'application/pdf' : 'text/csv' });
      const url = window.URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = `smartbank-statement.${format}`;
      a.click();
      window.URL.revokeObjectURL(url);
    } catch (err) {
      setError(extractError(err, `Failed to export ${format.toUpperCase()}`));
    }
  };

  return (
    <AppLayout>
      <div className="space-y-6">
        <div className="flex flex-wrap items-center justify-between gap-4">
          <div>
            <h1 className="text-2xl font-extrabold text-slate-900 dark:text-white">Transaction History</h1>
            <p className="text-xs text-slate-500 dark:text-slate-400">Filter by date, type, or Transaction ID and export official statements</p>
          </div>
          <div className="flex gap-2">
            <button onClick={() => handleExport('csv')} className="btn-secondary">
              <FileSpreadsheet className="h-4 w-4 text-emerald-600 dark:text-emerald-400" /> Export CSV
            </button>
            <button onClick={() => handleExport('pdf')} className="btn-primary">
              <Download className="h-4 w-4" /> Export PDF
            </button>
          </div>
        </div>

        {/* Filters */}
        <div className="card grid gap-3 sm:grid-cols-2 lg:grid-cols-5">
          <div className="relative">
            <Search className="absolute left-3 top-3 h-4 w-4 text-slate-400" />
            <input
              value={filters.txnRef}
              onChange={(e) => { setPage(0); setFilters({ ...filters, txnRef: e.target.value }); }}
              className="input-field pl-9"
              placeholder="Transaction ID"
            />
          </div>
          <select
            value={filters.type}
            onChange={(e) => { setPage(0); setFilters({ ...filters, type: e.target.value }); }}
            className="input-field"
          >
            <option value="">All Types</option>
            <option value="DEPOSIT">Deposit</option>
            <option value="WITHDRAWAL">Withdrawal</option>
            <option value="TRANSFER_IN">Transfer In</option>
            <option value="TRANSFER_OUT">Transfer Out</option>
          </select>
          <input
            type="date"
            value={filters.startDate}
            onChange={(e) => { setPage(0); setFilters({ ...filters, startDate: e.target.value }); }}
            className="input-field"
          />
          <input
            type="date"
            value={filters.endDate}
            onChange={(e) => { setPage(0); setFilters({ ...filters, endDate: e.target.value }); }}
            className="input-field"
          />
          <button
            onClick={() => { setPage(0); setFilters({ txnRef: '', type: '', startDate: '', endDate: '' }); }}
            className="btn-secondary"
          >
            Reset Filters
          </button>
        </div>

        {error && <div className="card border-rose-200 bg-rose-50 text-sm text-rose-700 dark:border-rose-500/30 dark:bg-rose-500/15 dark:text-rose-300">{error}</div>}

        <div className="card overflow-x-auto p-0">
          <table className="w-full text-left text-sm">
            <thead className="bg-slate-50 text-xs uppercase text-slate-500 border-b border-slate-200 dark:bg-slate-800/80 dark:text-slate-400 dark:border-slate-700">
              <tr>
                <th className="px-4 py-3.5">Date</th>
                <th className="px-4 py-3.5">Txn Ref</th>
                <th className="px-4 py-3.5">Type</th>
                <th className="px-4 py-3.5">Remarks</th>
                <th className="px-4 py-3.5">Channel</th>
                <th className="px-4 py-3.5 text-right">Amount</th>
                <th className="px-4 py-3.5 text-right">Balance</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
              {loading ? (
                <tr><td colSpan={7} className="px-4 py-10 text-center text-slate-400 dark:text-slate-500">Loading transactions...</td></tr>
              ) : data.content.length === 0 ? (
                <tr><td colSpan={7} className="px-4 py-10 text-center text-slate-400 dark:text-slate-500">No matching transactions found.</td></tr>
              ) : data.content.map((t) => (
                <tr key={t.id} className="hover:bg-slate-50/70 dark:hover:bg-slate-800/50">
                  <td className="px-4 py-3 text-xs text-slate-600 dark:text-slate-400">{formatDateTime(t.createdAt)}</td>
                  <td className="px-4 py-3 font-mono text-xs font-semibold text-slate-900 dark:text-slate-100">{t.transactionRef}</td>
                  <td className="px-4 py-3 text-xs font-semibold text-slate-700 dark:text-slate-300">{t.transactionType}</td>
                  <td className="px-4 py-3 text-xs text-slate-600 dark:text-slate-400 max-w-xs truncate">{t.remarks || '-'}</td>
                  <td className="px-4 py-3">
                    <span className={`rounded-full border px-2 py-0.5 text-[10px] font-bold ${statusBadgeClass(t.status)}`}>
                      {t.channel}
                    </span>
                  </td>
                  <td className={`px-4 py-3 text-right font-bold ${t.direction === 'CREDIT' ? 'text-emerald-700 dark:text-emerald-400' : 'text-rose-700 dark:text-rose-400'}`}>
                    {t.direction === 'CREDIT' ? '+' : '-'}{formatCurrency(t.amount)}
                  </td>
                  <td className="px-4 py-3 text-right font-semibold text-slate-900 dark:text-slate-100">{formatCurrency(t.balanceAfter)}</td>
                </tr>
              ))}
            </tbody>
          </table>

          {data.totalPages > 1 && (
            <div className="flex items-center justify-between border-t border-slate-200 px-5 py-3 text-xs text-slate-600 dark:border-slate-800 dark:text-slate-400">
              <span>Page {page + 1} of {data.totalPages} ({data.totalElements} records)</span>
              <div className="flex gap-2">
                <button disabled={page === 0} onClick={() => setPage((p) => p - 1)} className="btn-secondary py-1.5 px-3 text-xs">
                  Previous
                </button>
                <button disabled={page + 1 >= data.totalPages} onClick={() => setPage((p) => p + 1)} className="btn-secondary py-1.5 px-3 text-xs">
                  Next
                </button>
              </div>
            </div>
          )}
        </div>
      </div>
    </AppLayout>
  );
}
