import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  Wallet, ArrowLeftRight, ArrowDownCircle, ArrowUpCircle, FileText,
  History, KeyRound, UserCircle, Eye, EyeOff, TrendingUp, TrendingDown,
  BellRing, ArrowUpRight, ArrowDownLeft
} from 'lucide-react';
import { BarChart, Bar, XAxis, YAxis, Tooltip, ResponsiveContainer, CartesianGrid } from 'recharts';
import AppLayout from '../components/AppLayout';
import apiClient, { extractError } from '../api/client';
import { useTheme } from '../context/ThemeContext';
import { formatCurrency, formatDateTime, statusBadgeClass } from '../utils/format';

const QUICK_ACTIONS = [
  { to: '/balance', label: 'Check Balance', icon: Wallet, color: 'bg-blue-50 text-bank-blue dark:bg-blue-500/15 dark:text-blue-300' },
  { to: '/transfer', label: 'Money Transfer', icon: ArrowLeftRight, color: 'bg-indigo-50 text-indigo-700 dark:bg-indigo-500/15 dark:text-indigo-300' },
  { to: '/deposit', label: 'Deposit Money', icon: ArrowDownCircle, color: 'bg-emerald-50 text-emerald-700 dark:bg-emerald-500/15 dark:text-emerald-300' },
  { to: '/withdraw', label: 'Withdraw Money', icon: ArrowUpCircle, color: 'bg-amber-50 text-amber-700 dark:bg-amber-500/15 dark:text-amber-300' },
  { to: '/mini-statement', label: 'Mini Statement', icon: FileText, color: 'bg-sky-50 text-sky-700 dark:bg-sky-500/15 dark:text-sky-300' },
  { to: '/transactions', label: 'Transaction History', icon: History, color: 'bg-violet-50 text-violet-700 dark:bg-violet-500/15 dark:text-violet-300' },
  { to: '/pin', label: 'Change PIN', icon: KeyRound, color: 'bg-rose-50 text-rose-700 dark:bg-rose-500/15 dark:text-rose-300' },
  { to: '/profile', label: 'Profile Management', icon: UserCircle, color: 'bg-slate-100 text-slate-700 dark:bg-slate-800 dark:text-slate-300' }
];

export default function CustomerDashboardPage() {
  const { isDark } = useTheme();
  const [data, setData] = useState(null);
  const [announcements, setAnnouncements] = useState([]);
  const [showFullAccount, setShowFullAccount] = useState(false);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    Promise.all([apiClient.get('/accounts/dashboard'), apiClient.get('/announcements')])
      .then(([dashRes, annRes]) => {
        setData(dashRes.data.data);
        setAnnouncements(annRes.data.data || []);
      })
      .catch((err) => setError(extractError(err, 'Failed to load dashboard')))
      .finally(() => setLoading(false));
  }, []);

  if (loading) {
    return (
      <AppLayout>
        <div className="py-20 text-center text-sm text-slate-500 dark:text-slate-400">Loading your SmartBank dashboard...</div>
      </AppLayout>
    );
  }

  if (error || !data) {
    return (
      <AppLayout>
        <div className="card border-rose-200 bg-rose-50 text-rose-700 dark:border-rose-500/30 dark:bg-rose-500/15 dark:text-rose-300 text-sm">{error || 'Unable to load account'}</div>
      </AppLayout>
    );
  }

  const { profile, account, monthlyIncome, monthlySpending, unreadNotifications, recentTransactions, analytics } = data;

  return (
    <AppLayout unreadCount={unreadNotifications}>
      <div className="space-y-6">
        {/* Top Hero Account Card + Monthly Stats */}
        <div className="grid gap-6 lg:grid-cols-3">
          <div className="lg:col-span-2 rounded-3xl bg-gradient-to-br from-bank-navy via-bank-blue to-blue-700 p-6 sm:p-7 text-white shadow-lg relative overflow-hidden">
            <div className="flex flex-wrap items-start justify-between gap-4">
              <div>
                <p className="text-xs font-bold uppercase tracking-widest text-amber-300">
                  {account.accountType} ACCOUNT • {account.branchName}
                </p>
                <div className="mt-2 flex items-center gap-2">
                  <span className="font-mono text-sm text-blue-100">
                    {showFullAccount ? account.accountNumber : account.maskedAccountNumber}
                  </span>
                  <button
                    onClick={() => setShowFullAccount(!showFullAccount)}
                    className="rounded-lg bg-white/10 p-1 hover:bg-white/20"
                    title={showFullAccount ? 'Hide Account Number' : 'Show Account Number'}
                  >
                    {showFullAccount ? <EyeOff className="h-3.5 w-3.5" /> : <Eye className="h-3.5 w-3.5" />}
                  </button>
                </div>
              </div>
              <span className="rounded-full bg-white/15 px-3 py-1 text-xs font-bold text-emerald-300 ring-1 ring-emerald-300/30">
                {account.status}
              </span>
            </div>

            <div className="mt-6">
              <p className="text-xs text-blue-200">Available Balance</p>
              <p className="mt-1 text-3xl sm:text-4xl font-extrabold tracking-tight">
                {formatCurrency(account.balance)}
              </p>
            </div>

            <div className="mt-6 grid grid-cols-2 sm:grid-cols-3 gap-4 border-t border-white/15 pt-4 text-xs">
              <div>
                <p className="text-blue-200">Customer ID</p>
                <p className="font-mono font-semibold">{profile.customerId}</p>
              </div>
              <div>
                <p className="text-blue-200">IFSC Code</p>
                <p className="font-mono font-semibold">{account.ifscCode}</p>
              </div>
              <div>
                <p className="text-blue-200">ATM PIN Status</p>
                <p className="font-semibold text-amber-300">
                  {account.pinSet ? 'Active & Secured' : 'Not Configured'}
                </p>
              </div>
            </div>
          </div>

          <div className="grid gap-4">
            <div className="card flex items-center justify-between">
              <div>
                <p className="text-xs font-semibold uppercase tracking-wider text-slate-500 dark:text-slate-400">Monthly Income</p>
                <p className="mt-1 text-2xl font-extrabold text-emerald-700 dark:text-emerald-400">{formatCurrency(monthlyIncome)}</p>
                <p className="mt-1 text-xs text-slate-400 dark:text-slate-500">Credits this month</p>
              </div>
              <div className="rounded-2xl bg-emerald-50 p-3 text-emerald-600 dark:bg-emerald-500/15 dark:text-emerald-400">
                <TrendingUp className="h-6 w-6" />
              </div>
            </div>

            <div className="card flex items-center justify-between">
              <div>
                <p className="text-xs font-semibold uppercase tracking-wider text-slate-500 dark:text-slate-400">Monthly Spending</p>
                <p className="mt-1 text-2xl font-extrabold text-rose-700 dark:text-rose-400">{formatCurrency(monthlySpending)}</p>
                <p className="mt-1 text-xs text-slate-400 dark:text-slate-500">Debits & transfers this month</p>
              </div>
              <div className="rounded-2xl bg-rose-50 p-3 text-rose-600 dark:bg-rose-500/15 dark:text-rose-400">
                <TrendingDown className="h-6 w-6" />
              </div>
            </div>
          </div>
        </div>

        {/* 8 Quick Actions */}
        <div className="card">
          <div className="mb-4 flex items-center justify-between">
            <h2 className="text-base font-bold text-slate-900 dark:text-white">Quick Banking Actions</h2>
            <Link to="/atm" className="text-xs font-bold text-bank-blue hover:underline dark:text-blue-300">
              Open Virtual ATM Mode →
            </Link>
          </div>
          <div className="grid grid-cols-2 gap-3 sm:grid-cols-4 lg:grid-cols-8">
            {QUICK_ACTIONS.map((action) => {
              const Icon = action.icon;
              return (
                <Link
                  key={action.to}
                  to={action.to}
                  className="group flex flex-col items-center rounded-2xl border border-slate-100 bg-slate-50/70 p-3.5 text-center transition hover:-translate-y-0.5 hover:border-blue-200 hover:bg-white hover:shadow-sm dark:border-slate-800 dark:bg-slate-800/60 dark:hover:border-blue-500/40 dark:hover:bg-slate-800"
                >
                  <div className={`mb-2.5 rounded-xl p-2.5 ${action.color}`}>
                    <Icon className="h-5 w-5" />
                  </div>
                  <span className="text-xs font-semibold text-slate-700 group-hover:text-bank-blue dark:text-slate-300 dark:group-hover:text-blue-300">
                    {action.label}
                  </span>
                </Link>
              );
            })}
          </div>
        </div>

        {/* Chart + Recent Transactions */}
        <div className="grid gap-6 lg:grid-cols-5">
          <div className="card lg:col-span-2">
            <h2 className="text-base font-bold text-slate-900 dark:text-white">Income vs Expense (6 Months)</h2>
            <p className="text-xs text-slate-500 dark:text-slate-400 mb-4">Real-time ledger analytics</p>
            <div className="h-64">
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={analytics}>
                  <CartesianGrid strokeDasharray="3 3" stroke={isDark ? '#334155' : '#e2e8f0'} />
                  <XAxis dataKey="month" tick={{ fontSize: 12, fill: isDark ? '#94a3b8' : '#475569' }} />
                  <YAxis tick={{ fontSize: 11, fill: isDark ? '#94a3b8' : '#475569' }} />
                  <Tooltip
                    contentStyle={{
                      backgroundColor: isDark ? '#0f172a' : '#ffffff',
                      borderColor: isDark ? '#334155' : '#e2e8f0',
                      color: isDark ? '#f1f5f9' : '#0f172a',
                      borderRadius: '0.75rem'
                    }}
                  />
                  <Bar dataKey="income" name="Income" fill={isDark ? '#3b82f6' : '#0B3C8A'} radius={[6, 6, 0, 0]} />
                  <Bar dataKey="expense" name="Expense" fill="#D4AF37" radius={[6, 6, 0, 0]} />
                </BarChart>
              </ResponsiveContainer>
            </div>
          </div>

          <div className="card lg:col-span-3">
            <div className="mb-4 flex items-center justify-between">
              <div>
                <h2 className="text-base font-bold text-slate-900 dark:text-white">Recent Transactions</h2>
                <p className="text-xs text-slate-500 dark:text-slate-400">Latest account activity</p>
              </div>
              <Link to="/transactions" className="text-xs font-semibold text-bank-blue hover:underline dark:text-blue-300">
                View All
              </Link>
            </div>

            {recentTransactions.length === 0 ? (
              <p className="py-10 text-center text-sm text-slate-400 dark:text-slate-500">No transactions recorded yet.</p>
            ) : (
              <div className="divide-y divide-slate-100 dark:divide-slate-800">
                {recentTransactions.map((t) => (
                  <div key={t.id} className="flex items-center justify-between py-3">
                    <div className="flex items-center gap-3 min-w-0">
                      <div className={`rounded-xl p-2 ${t.direction === 'CREDIT' ? 'bg-emerald-50 text-emerald-600 dark:bg-emerald-500/15 dark:text-emerald-400' : 'bg-rose-50 text-rose-600 dark:bg-rose-500/15 dark:text-rose-400'}`}>
                        {t.direction === 'CREDIT' ? <ArrowDownLeft className="h-4 w-4" /> : <ArrowUpRight className="h-4 w-4" />}
                      </div>
                      <div className="min-w-0">
                        <p className="truncate text-sm font-semibold text-slate-900 dark:text-slate-100">{t.remarks || t.transactionType}</p>
                        <p className="text-xs text-slate-500 dark:text-slate-400">
                          <span className="font-mono">{t.transactionRef}</span> • {formatDateTime(t.createdAt)}
                        </p>
                      </div>
                    </div>
                    <div className="text-right ml-3">
                      <p className={`text-sm font-bold ${t.direction === 'CREDIT' ? 'text-emerald-700 dark:text-emerald-400' : 'text-rose-700 dark:text-rose-400'}`}>
                        {t.direction === 'CREDIT' ? '+' : '-'}{formatCurrency(t.amount)}
                      </p>
                      <span className={`inline-block rounded-full border px-2 py-0.5 text-[10px] font-semibold ${statusBadgeClass(t.status)}`}>
                        {t.channel}
                      </span>
                    </div>
                  </div>
                ))}
              </div>
            )}
          </div>
        </div>

        {/* Announcements */}
        {announcements.length > 0 && (
          <div className="card bg-gradient-to-r from-amber-50 to-white border-amber-200/80 dark:from-amber-500/10 dark:to-slate-900 dark:border-amber-500/30">
            <div className="flex items-center gap-2 mb-3">
              <BellRing className="h-4 w-4 text-amber-600 dark:text-amber-400" />
              <h2 className="text-sm font-bold text-slate-900 dark:text-white">Bank Service Announcements</h2>
            </div>
            <div className="grid gap-3 sm:grid-cols-2">
              {announcements.map((a) => (
                <div key={a.id} className="rounded-xl bg-white p-3.5 border border-amber-100 dark:bg-slate-800/80 dark:border-slate-700">
                  <p className="text-xs font-bold text-bank-navy dark:text-amber-300">{a.title}</p>
                  <p className="mt-1 text-xs text-slate-600 dark:text-slate-300">{a.content}</p>
                </div>
              ))}
            </div>
          </div>
        )}
      </div>
    </AppLayout>
  );
}
