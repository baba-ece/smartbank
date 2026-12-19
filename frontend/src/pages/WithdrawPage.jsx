import React, { useState } from 'react';
import { ArrowUpCircle } from 'lucide-react';
import AppLayout from '../components/AppLayout';
import TransactionReceiptModal from '../components/TransactionReceiptModal';
import apiClient, { extractError, generateIdempotencyKey } from '../api/client';

const QUICK_AMOUNTS = [500, 1000, 2000, 5000, 10000];

export default function WithdrawPage() {
  const [amount, setAmount] = useState('');
  const [pin, setPin] = useState('');
  const [remarks, setRemarks] = useState('');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [receipt, setReceipt] = useState(null);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      const res = await apiClient.post('/transactions/withdraw', {
        amount: Number(amount),
        pin,
        remarks: remarks || 'Cash Withdrawal',
        idempotencyKey: generateIdempotencyKey()
      });
      setReceipt(res.data.data);
      setAmount('');
      setPin('');
      setRemarks('');
    } catch (err) {
      setError(extractError(err, 'Withdrawal failed'));
    } finally {
      setLoading(false);
    }
  };

  return (
    <AppLayout>
      <div className="max-w-xl mx-auto">
        <div className="card">
          <div className="flex items-center gap-3 mb-5">
            <div className="rounded-xl bg-amber-50 p-3 text-amber-600 dark:bg-amber-500/15 dark:text-amber-400">
              <ArrowUpCircle className="h-6 w-6" />
            </div>
            <div>
              <h1 className="text-xl font-extrabold text-slate-900 dark:text-white">Cash Withdrawal</h1>
              <p className="text-xs text-slate-500 dark:text-slate-400">Protected by 4-digit ATM PIN and daily withdrawal limit validation</p>
            </div>
          </div>

          {error && <div className="mb-4 rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700 dark:border-rose-500/30 dark:bg-rose-500/15 dark:text-rose-300">{error}</div>}

          <form onSubmit={handleSubmit} className="space-y-4">
            <div>
              <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300 mb-2">Quick Amount</label>
              <div className="flex flex-wrap gap-2">
                {QUICK_AMOUNTS.map((val) => (
                  <button
                    key={val}
                    type="button"
                    onClick={() => setAmount(String(val))}
                    className="rounded-xl border border-slate-200 bg-slate-50 px-3 py-1.5 text-xs font-semibold text-slate-700 hover:border-bank-blue hover:text-bank-blue dark:border-slate-700 dark:bg-slate-800 dark:text-slate-200 dark:hover:border-blue-400 dark:hover:text-blue-300"
                  >
                    ₹{val.toLocaleString('en-IN')}
                  </button>
                ))}
              </div>
            </div>

            <div>
              <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300 mb-1">Withdrawal Amount (INR) *</label>
              <input
                type="number"
                required
                min="1"
                max="50000"
                step="0.01"
                value={amount}
                onChange={(e) => setAmount(e.target.value)}
                className="input-field"
                placeholder="Max ₹50,000 per withdrawal"
              />
            </div>

            <div>
              <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300 mb-1">4-Digit ATM Transaction PIN *</label>
              <input
                type="password"
                required
                pattern="[0-9]{4}"
                maxLength={4}
                value={pin}
                onChange={(e) => setPin(e.target.value)}
                className="input-field"
                placeholder="••••"
              />
            </div>

            <div>
              <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300 mb-1">Remarks (Optional)</label>
              <input
                maxLength={200}
                value={remarks}
                onChange={(e) => setRemarks(e.target.value)}
                className="input-field"
                placeholder="e.g. Personal Expense"
              />
            </div>

            <button type="submit" disabled={loading} className="btn-primary w-full py-3">
              {loading ? 'Verifying & Processing...' : 'Confirm Withdrawal'}
            </button>
          </form>
        </div>
      </div>

      <TransactionReceiptModal transaction={receipt} onClose={() => setReceipt(null)} />
    </AppLayout>
  );
}
