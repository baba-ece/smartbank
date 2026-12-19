import React, { useEffect, useState } from 'react';
import { RefreshCw, CreditCard, ShieldCheck } from 'lucide-react';
import AppLayout from '../components/AppLayout';
import apiClient, { extractError } from '../api/client';
import { formatCurrency, statusBadgeClass } from '../utils/format';

export default function BalanceEnquiryPage() {
  const [account, setAccount] = useState(null);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [error, setError] = useState('');

  const fetchBalance = async (isRefresh = false) => {
    if (isRefresh) setRefreshing(true);
    setError('');
    try {
      const res = await apiClient.get('/accounts/summary');
      setAccount(res.data.data);
    } catch (err) {
      setError(extractError(err, 'Failed to load balance'));
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  };

  useEffect(() => {
    fetchBalance(false);
  }, []);

  return (
    <AppLayout>
      <div className="max-w-4xl mx-auto space-y-6">
        <div className="flex items-center justify-between">
          <div>
            <h1 className="text-2xl font-extrabold text-slate-900 dark:text-white">Balance Enquiry</h1>
            <p className="text-sm text-slate-500 dark:text-slate-400">Live account balance and daily transaction limits</p>
          </div>
          <button onClick={() => fetchBalance(true)} disabled={refreshing} className="btn-primary">
            <RefreshCw className={`h-4 w-4 ${refreshing ? 'animate-spin' : ''}`} />
            {refreshing ? 'Refreshing...' : 'Refresh Balance'}
          </button>
        </div>

        {error && <div className="card border-rose-200 bg-rose-50 text-sm text-rose-700 dark:border-rose-500/30 dark:bg-rose-500/15 dark:text-rose-300">{error}</div>}

        {loading ? (
          <div className="card py-12 text-center text-sm text-slate-500 dark:text-slate-400">Fetching account details...</div>
        ) : account && (
          <div className="grid gap-6 md:grid-cols-2">
            <div className="rounded-3xl bg-gradient-to-br from-bank-navy to-bank-blue p-7 text-white shadow-lg">
              <div className="flex items-center justify-between">
                <span className="text-xs font-bold uppercase tracking-widest text-amber-300">{account.accountType} ACCOUNT</span>
                <span className={`rounded-full border px-2.5 py-0.5 text-[11px] font-bold ${statusBadgeClass(account.status)}`}>
                  {account.status}
                </span>
              </div>
              <p className="mt-6 text-xs text-blue-200">Available Balance</p>
              <p className="mt-1 text-4xl font-extrabold">{formatCurrency(account.balance)}</p>
              <dl className="mt-6 space-y-2 border-t border-white/15 pt-4 text-xs">
                <div className="flex justify-between">
                  <dt className="text-blue-200">Account Number</dt>
                  <dd className="font-mono font-semibold">{account.accountNumber}</dd>
                </div>
                <div className="flex justify-between">
                  <dt className="text-blue-200">IFSC Code</dt>
                  <dd className="font-mono font-semibold">{account.ifscCode}</dd>
                </div>
                <div className="flex justify-between">
                  <dt className="text-blue-200">Branch</dt>
                  <dd className="font-medium">{account.branchName}</dd>
                </div>
              </dl>
            </div>

            <div className="space-y-6">
              <div className="card">
                <div className="flex items-center gap-2 mb-4">
                  <ShieldCheck className="h-5 w-5 text-bank-blue dark:text-blue-300" />
                  <h2 className="text-base font-bold text-slate-900 dark:text-white">Daily Limits Usage</h2>
                </div>
                <div className="space-y-4">
                  <div>
                    <div className="flex justify-between text-xs mb-1">
                      <span className="font-medium text-slate-600 dark:text-slate-400">Cash Withdrawal Limit</span>
                      <span className="font-semibold text-slate-900 dark:text-slate-100">
                        {formatCurrency(account.todayWithdrawn)} / {formatCurrency(account.dailyWithdrawalLimit)}
                      </span>
                    </div>
                    <div className="h-2 rounded-full bg-slate-100 dark:bg-slate-800 overflow-hidden">
                      <div
                        className="h-full bg-bank-blue dark:bg-blue-500 rounded-full"
                        style={{ width: `${Math.min(100, (Number(account.todayWithdrawn) / Number(account.dailyWithdrawalLimit || 1)) * 100)}%` }}
                      />
                    </div>
                  </div>

                  <div>
                    <div className="flex justify-between text-xs mb-1">
                      <span className="font-medium text-slate-600 dark:text-slate-400">Fund Transfer Limit</span>
                      <span className="font-semibold text-slate-900 dark:text-slate-100">
                        {formatCurrency(account.todayTransferred)} / {formatCurrency(account.dailyTransferLimit)}
                      </span>
                    </div>
                    <div className="h-2 rounded-full bg-slate-100 dark:bg-slate-800 overflow-hidden">
                      <div
                        className="h-full bg-amber-500 rounded-full"
                        style={{ width: `${Math.min(100, (Number(account.todayTransferred) / Number(account.dailyTransferLimit || 1)) * 100)}%` }}
                      />
                    </div>
                  </div>
                </div>
              </div>

              <div className="card">
                <div className="flex items-center justify-between">
                  <div className="flex items-center gap-3">
                    <div className="rounded-xl bg-bank-sky p-2.5 text-bank-blue dark:bg-blue-500/15 dark:text-blue-300">
                      <CreditCard className="h-5 w-5" />
                    </div>
                    <div>
                      <p className="text-xs text-slate-500 dark:text-slate-400">Linked Virtual ATM Card</p>
                      <p className="font-mono text-sm font-bold text-slate-900 dark:text-slate-100">{account.maskedCardNumber}</p>
                    </div>
                  </div>
                  <span className={`rounded-full border px-2.5 py-0.5 text-xs font-semibold ${statusBadgeClass(account.cardStatus)}`}>
                    {account.cardStatus}
                  </span>
                </div>
              </div>
            </div>
          </div>
        )}
      </div>
    </AppLayout>
  );
}
