import React, { useState } from 'react';
import { ArrowDownCircle } from 'lucide-react';
import AppLayout from '../components/AppLayout';
import TransactionReceiptModal from '../components/TransactionReceiptModal';
import apiClient, { extractError, generateIdempotencyKey } from '../api/client';

const QUICK_AMOUNTS = [500, 1000, 2000, 5000, 10000];

export default function DepositPage() {
  const [amount, setAmount] = useState('');
  const [remarks, setRemarks] = useState('');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [receipt, setReceipt] = useState(null);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      const res = await apiClient.post('/transactions/deposit', {
        amount: Number(amount),
        remarks: remarks || 'Cash Deposit',
        idempotencyKey: generateIdempotencyKey()
      });
      setReceipt(res.data.data);
      setAmount('');
      setRemarks('');
    } catch (err) {
      setError(extractError(err, 'Deposit failed'));
    } finally {
      setLoading(false);
    }
  };

  return (
    <AppLayout>
      <div className="max-w-xl mx-auto">
        <div className="card">
          <div className="flex items-center gap-3 mb-5">
            <div className="rounded-xl bg-emerald-50 p-3 text-emerald-600 dark:bg-emerald-500/15 dark:text-emerald-400">
              <ArrowDownCircle className="h-6 w-6" />
            </div>
            <div>
              <h1 className="text-xl font-extrabold text-slate-900 dark:text-white">Cash Deposit</h1>
              <p className="text-xs text-slate-500 dark:text-slate-400">Simulate instant cash deposit into your primary SmartBank account</p>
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
              <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300 mb-1">Deposit Amount (INR) *</label>
              <input
                type="number"
                required
                min="1"
                max="500000"
                step="0.01"
                value={amount}
                onChange={(e) => setAmount(e.target.value)}
                className="input-field"
                placeholder="Enter amount (e.g. 2500)"
              />
            </div>

            <div>
              <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300 mb-1">Remarks (Optional)</label>
              <input
                maxLength={200}
                value={remarks}
                onChange={(e) => setRemarks(e.target.value)}
                className="input-field"
                placeholder="e.g. Branch Cash Deposit"
              />
            </div>

            <button type="submit" disabled={loading} className="btn-primary w-full py-3">
              {loading ? 'Processing Deposit...' : 'Deposit Funds'}
            </button>
          </form>
        </div>
      </div>

      <TransactionReceiptModal transaction={receipt} onClose={() => setReceipt(null)} />
    </AppLayout>
  );
}
