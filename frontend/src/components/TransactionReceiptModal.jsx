import React from 'react';
import { CheckCircle2, Printer, X } from 'lucide-react';
import { formatCurrency, formatDateTime } from '../utils/format';

export default function TransactionReceiptModal({ transaction, onClose }) {
  if (!transaction) return null;

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/60 p-4 backdrop-blur-sm dark:bg-slate-950/75">
      <div className="w-full max-w-md rounded-2xl bg-white p-6 shadow-2xl border border-slate-200 dark:bg-slate-900 dark:border-slate-800">
        <div className="flex items-start justify-between">
          <div className="flex items-center gap-3">
            <div className="rounded-full bg-emerald-100 p-2 text-emerald-600 dark:bg-emerald-500/20 dark:text-emerald-300">
              <CheckCircle2 className="h-6 w-6" />
            </div>
            <div>
              <h3 className="text-lg font-bold text-slate-900 dark:text-white">Transaction Successful</h3>
              <p className="text-xs text-slate-500 dark:text-slate-400">SmartBank Verified Digital Receipt</p>
            </div>
          </div>
          <button onClick={onClose} className="rounded-lg p-1 text-slate-400 hover:bg-slate-100 hover:text-slate-700 dark:hover:bg-slate-800 dark:hover:text-slate-200">
            <X className="h-5 w-5" />
          </button>
        </div>

        <div className="my-5 rounded-xl bg-slate-50 p-4 text-center border border-slate-100 dark:bg-slate-800/70 dark:border-slate-700">
          <p className="text-xs font-semibold uppercase tracking-wider text-slate-500 dark:text-slate-400">{transaction.transactionType}</p>
          <p className="mt-1 text-3xl font-extrabold text-bank-navy dark:text-blue-300">{formatCurrency(transaction.amount)}</p>
        </div>

        <dl className="space-y-2.5 text-sm">
          <div className="flex justify-between border-b border-slate-100 pb-2 dark:border-slate-800">
            <dt className="text-slate-500 dark:text-slate-400">Reference No</dt>
            <dd className="font-mono font-semibold text-slate-900 dark:text-slate-100">{transaction.transactionRef}</dd>
          </div>
          <div className="flex justify-between border-b border-slate-100 pb-2 dark:border-slate-800">
            <dt className="text-slate-500 dark:text-slate-400">Date & Time</dt>
            <dd className="text-slate-800 dark:text-slate-200">{formatDateTime(transaction.createdAt)}</dd>
          </div>
          {transaction.counterpartyAccountNumber && (
            <div className="flex justify-between border-b border-slate-100 pb-2 dark:border-slate-800">
              <dt className="text-slate-500 dark:text-slate-400">Counterparty Account</dt>
              <dd className="font-mono text-slate-800 dark:text-slate-200">{transaction.counterpartyAccountNumber}</dd>
            </div>
          )}
          <div className="flex justify-between border-b border-slate-100 pb-2 dark:border-slate-800">
            <dt className="text-slate-500 dark:text-slate-400">Channel</dt>
            <dd className="font-medium text-slate-800 dark:text-slate-200">{transaction.channel}</dd>
          </div>
          <div className="flex justify-between border-b border-slate-100 pb-2 dark:border-slate-800">
            <dt className="text-slate-500 dark:text-slate-400">Available Balance</dt>
            <dd className="font-bold text-emerald-700 dark:text-emerald-400">{formatCurrency(transaction.balanceAfter)}</dd>
          </div>
          {transaction.remarks && (
            <div className="flex justify-between">
              <dt className="text-slate-500 dark:text-slate-400">Remarks</dt>
              <dd className="text-right text-slate-800 dark:text-slate-200">{transaction.remarks}</dd>
            </div>
          )}
        </dl>

        <div className="mt-6 flex gap-3">
          <button onClick={() => window.print()} className="btn-secondary flex-1">
            <Printer className="h-4 w-4" /> Print
          </button>
          <button onClick={onClose} className="btn-primary flex-1">
            Done
          </button>
        </div>
      </div>
    </div>
  );
}
