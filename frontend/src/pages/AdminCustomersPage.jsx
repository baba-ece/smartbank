import React, { useEffect, useState, useCallback } from 'react';
import { Search, Users } from 'lucide-react';
import AppLayout from '../components/AppLayout';
import apiClient, { extractError } from '../api/client';
import { formatCurrency, statusBadgeClass } from '../utils/format';

export default function AdminCustomersPage() {
  const [query, setQuery] = useState('');
  const [page, setPage] = useState(0);
  const [data, setData] = useState({ content: [], totalElements: 0, totalPages: 0 });
  const [selected, setSelected] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const load = useCallback(() => {
    setLoading(true);
    apiClient.get('/admin/customers', { params: { query: query || undefined, page, size: 10 } })
      .then((res) => setData(res.data.data))
      .catch((err) => setError(extractError(err, 'Failed to load customers')))
      .finally(() => setLoading(false));
  }, [query, page]);

  useEffect(() => { load(); }, [load]);

  const handleStatusChange = async (accountId, newStatus) => {
    setError('');
    try {
      await apiClient.patch(`/admin/accounts/${accountId}/status`, {
        status: newStatus,
        reason: `Admin set status to ${newStatus}`
      });
      load();
      if (selected?.accountId === accountId) {
        setSelected((prev) => ({ ...prev, accountStatus: newStatus }));
      }
    } catch (err) {
      setError(extractError(err, 'Failed to update account status'));
    }
  };

  return (
    <AppLayout>
      <div className="space-y-6">
        <div className="flex flex-wrap items-center justify-between gap-4">
          <div className="flex items-center gap-3">
            <div className="rounded-xl bg-blue-50 p-2.5 text-bank-blue dark:bg-blue-500/15 dark:text-blue-300"><Users className="h-5 w-5" /></div>
            <div>
              <h1 className="text-2xl font-extrabold text-slate-900 dark:text-white">Customer Account Management</h1>
              <p className="text-xs text-slate-500 dark:text-slate-400">Search by account number, customer ID, or name (credentials & PINs strictly hidden)</p>
            </div>
          </div>

          <div className="relative w-full sm:w-80">
            <Search className="absolute left-3 top-3 h-4 w-4 text-slate-400" />
            <input
              value={query}
              onChange={(e) => { setPage(0); setQuery(e.target.value); }}
              className="input-field pl-9"
              placeholder="Search account no or name..."
            />
          </div>
        </div>

        {error && <div className="card border-rose-200 bg-rose-50 text-sm text-rose-700 dark:border-rose-500/30 dark:bg-rose-500/15 dark:text-rose-300">{error}</div>}

        <div className="card overflow-x-auto p-0">
          <table className="w-full text-left text-sm">
            <thead className="bg-slate-50 text-xs uppercase text-slate-500 border-b border-slate-200 dark:bg-slate-800/80 dark:text-slate-400 dark:border-slate-700">
              <tr>
                <th className="px-4 py-3.5">Customer ID</th>
                <th className="px-4 py-3.5">Full Name</th>
                <th className="px-4 py-3.5">Account Number</th>
                <th className="px-4 py-3.5">Type</th>
                <th className="px-4 py-3.5 text-right">Balance</th>
                <th className="px-4 py-3.5">Status</th>
                <th className="px-4 py-3.5 text-right">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
              {loading ? (
                <tr><td colSpan={7} className="px-4 py-10 text-center text-slate-400 dark:text-slate-500">Loading customers...</td></tr>
              ) : data.content.length === 0 ? (
                <tr><td colSpan={7} className="px-4 py-10 text-center text-slate-400 dark:text-slate-500">No customers found.</td></tr>
              ) : data.content.map((c) => (
                <tr key={c.customerDbId} className="hover:bg-slate-50/70 dark:hover:bg-slate-800/50">
                  <td className="px-4 py-3 font-mono text-xs font-bold text-bank-blue dark:text-blue-300">{c.customerId}</td>
                  <td className="px-4 py-3">
                    <p className="font-semibold text-slate-900 dark:text-slate-100">{c.fullName}</p>
                    <p className="text-xs text-slate-500 dark:text-slate-400">{c.email}</p>
                  </td>
                  <td className="px-4 py-3 font-mono text-xs text-slate-800 dark:text-slate-200">{c.accountNumber}</td>
                  <td className="px-4 py-3 text-xs font-medium dark:text-slate-300">{c.accountType}</td>
                  <td className="px-4 py-3 text-right font-bold text-slate-900 dark:text-slate-100">{formatCurrency(c.balance)}</td>
                  <td className="px-4 py-3">
                    <span className={`rounded-full border px-2.5 py-0.5 text-[10px] font-bold ${statusBadgeClass(c.accountStatus)}`}>
                      {c.accountStatus}
                    </span>
                  </td>
                  <td className="px-4 py-3 text-right space-x-2">
                    <button onClick={() => setSelected(c)} className="btn-secondary py-1 px-2.5 text-xs">Details</button>
                    {c.accountStatus === 'ACTIVE' ? (
                      <button onClick={() => handleStatusChange(c.accountId, 'INACTIVE')} className="rounded-lg border border-rose-200 px-2.5 py-1 text-xs font-semibold text-rose-700 hover:bg-rose-50 dark:border-rose-500/40 dark:text-rose-300 dark:hover:bg-rose-500/15">
                        Deactivate
                      </button>
                    ) : (
                      <button onClick={() => handleStatusChange(c.accountId, 'ACTIVE')} className="rounded-lg border border-emerald-200 px-2.5 py-1 text-xs font-semibold text-emerald-700 hover:bg-emerald-50 dark:border-emerald-500/40 dark:text-emerald-300 dark:hover:bg-emerald-500/15">
                        Activate
                      </button>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>

        {selected && (
          <div className="card border-blue-200 bg-blue-50/30 dark:border-blue-500/30 dark:bg-blue-500/10">
            <div className="flex items-center justify-between mb-3">
              <h2 className="text-base font-bold text-slate-900 dark:text-white">Customer Details: {selected.fullName}</h2>
              <button onClick={() => setSelected(null)} className="text-xs font-semibold text-slate-500 hover:underline dark:text-slate-400">Close</button>
            </div>
            <div className="grid gap-3 sm:grid-cols-3 text-xs dark:text-slate-200">
              <div><span className="text-slate-500 dark:text-slate-400 block">Customer ID</span><span className="font-mono font-bold">{selected.customerId}</span></div>
              <div><span className="text-slate-500 dark:text-slate-400 block">Phone</span><span className="font-semibold">{selected.phone}</span></div>
              <div><span className="text-slate-500 dark:text-slate-400 block">KYC Status</span><span className="font-bold text-emerald-700 dark:text-emerald-400">{selected.kycStatus}</span></div>
              <div><span className="text-slate-500 dark:text-slate-400 block">Address</span><span>{selected.address}</span></div>
              <div><span className="text-slate-500 dark:text-slate-400 block">Account Number</span><span className="font-mono font-semibold">{selected.accountNumber}</span></div>
              <div><span className="text-slate-500 dark:text-slate-400 block">Current Balance</span><span className="font-bold">{formatCurrency(selected.balance)}</span></div>
            </div>
          </div>
        )}
      </div>
    </AppLayout>
  );
}
