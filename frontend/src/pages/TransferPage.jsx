import React, { useEffect, useState } from 'react';
import { ArrowLeftRight, CheckCircle2, Search } from 'lucide-react';
import { useSearchParams } from 'react-router-dom';
import AppLayout from '../components/AppLayout';
import TransactionReceiptModal from '../components/TransactionReceiptModal';
import apiClient, { extractError, generateIdempotencyKey } from '../api/client';

export default function TransferPage() {
  const [searchParams] = useSearchParams();
  const [beneficiaries, setBeneficiaries] = useState([]);
  const [accountNumber, setAccountNumber] = useState(searchParams.get('to') || '');
  const [verifiedInfo, setVerifiedInfo] = useState(null);
  const [amount, setAmount] = useState('');
  const [pin, setPin] = useState('');
  const [remarks, setRemarks] = useState('');
  const [verifying, setVerifying] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');
  const [receipt, setReceipt] = useState(null);

  useEffect(() => {
    apiClient.get('/beneficiaries')
      .then((res) => setBeneficiaries(res.data.data || []))
      .catch(() => {});
  }, []);

  const handleVerify = async (acctToCheck = accountNumber) => {
    if (!acctToCheck) return;
    setError('');
    setVerifiedInfo(null);
    setVerifying(true);
    try {
      const res = await apiClient.get(`/transactions/verify-beneficiary/${acctToCheck.trim()}`);
      setVerifiedInfo(res.data.data);
    } catch (err) {
      setError(extractError(err, 'Unable to verify beneficiary account'));
    } finally {
      setVerifying(false);
    }
  };

  const handleTransfer = async (e) => {
    e.preventDefault();
    if (!verifiedInfo) {
      setError('Please verify the beneficiary account details before confirming transfer.');
      return;
    }
    setError('');
    setSubmitting(true);
    try {
      const res = await apiClient.post('/transactions/transfer', {
        beneficiaryAccountNumber: verifiedInfo.accountNumber,
        amount: Number(amount),
        pin,
        remarks: remarks || 'Fund Transfer',
        idempotencyKey: generateIdempotencyKey()
      });
      setReceipt(res.data.data);
      setAmount('');
      setPin('');
      setRemarks('');
    } catch (err) {
      setError(extractError(err, 'Fund transfer failed'));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <AppLayout>
      <div className="max-w-2xl mx-auto space-y-6">
        <div className="card">
          <div className="flex items-center gap-3 mb-5">
            <div className="rounded-xl bg-blue-50 p-3 text-bank-blue dark:bg-blue-500/15 dark:text-blue-300">
              <ArrowLeftRight className="h-6 w-6" />
            </div>
            <div>
              <h1 className="text-xl font-extrabold text-slate-900 dark:text-white">Fund Transfer</h1>
              <p className="text-xs text-slate-500 dark:text-slate-400">Atomic instant account-to-account transfer with beneficiary verification</p>
            </div>
          </div>

          {beneficiaries.length > 0 && (
            <div className="mb-5">
              <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300 mb-2">Quick Select Saved Beneficiary</label>
              <div className="flex flex-wrap gap-2">
                {beneficiaries.map((b) => (
                  <button
                    key={b.id}
                    type="button"
                    onClick={() => {
                      setAccountNumber(b.accountNumber);
                      handleVerify(b.accountNumber);
                    }}
                    className="rounded-xl border border-slate-200 bg-slate-50 px-3 py-1.5 text-xs font-semibold text-slate-700 hover:border-bank-blue hover:text-bank-blue dark:border-slate-700 dark:bg-slate-800 dark:text-slate-200 dark:hover:border-blue-400 dark:hover:text-blue-300"
                  >
                    {b.nickname || b.beneficiaryName} ({b.maskedAccountNumber})
                  </button>
                ))}
              </div>
            </div>
          )}

          {error && <div className="mb-4 rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700 dark:border-rose-500/30 dark:bg-rose-500/15 dark:text-rose-300">{error}</div>}

          <form onSubmit={handleTransfer} className="space-y-4">
            <div>
              <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300 mb-1">Beneficiary Account Number *</label>
              <div className="flex gap-2">
                <input
                  required
                  value={accountNumber}
                  onChange={(e) => {
                    setAccountNumber(e.target.value);
                    setVerifiedInfo(null);
                  }}
                  className="input-field font-mono"
                  placeholder="e.g. 401100001002"
                />
                <button
                  type="button"
                  onClick={() => handleVerify(accountNumber)}
                  disabled={verifying || !accountNumber}
                  className="btn-secondary whitespace-nowrap"
                >
                  <Search className="h-4 w-4" /> {verifying ? 'Checking...' : 'Verify'}
                </button>
              </div>
            </div>

            {verifiedInfo && (
              <div className="rounded-xl border border-emerald-200 bg-emerald-50/80 p-4 text-xs text-emerald-900 dark:border-emerald-500/30 dark:bg-emerald-500/15 dark:text-emerald-200">
                <div className="flex items-center gap-2 font-bold text-emerald-800 dark:text-emerald-300 mb-1">
                  <CheckCircle2 className="h-4 w-4" /> Beneficiary Verified
                </div>
                <p>Account Holder: <span className="font-bold">{verifiedInfo.accountHolderName}</span></p>
                <p>Bank / IFSC: {verifiedInfo.bankName} • <span className="font-mono">{verifiedInfo.ifscCode}</span> ({verifiedInfo.branchName})</p>
                <p>Account Status: <span className="font-semibold">{verifiedInfo.accountStatus}</span></p>
              </div>
            )}

            <div className="grid gap-4 sm:grid-cols-2">
              <div>
                <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300 mb-1">Amount (INR) *</label>
                <input
                  type="number"
                  required
                  min="1"
                  max="200000"
                  step="0.01"
                  value={amount}
                  onChange={(e) => setAmount(e.target.value)}
                  className="input-field"
                  placeholder="e.g. 2500"
                />
              </div>

              <div>
                <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300 mb-1">4-Digit ATM PIN *</label>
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
            </div>

            <div>
              <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300 mb-1">Transfer Remarks</label>
              <input
                maxLength={200}
                value={remarks}
                onChange={(e) => setRemarks(e.target.value)}
                className="input-field"
                placeholder="e.g. Monthly Rent / Tuition Fee"
              />
            </div>

            <button type="submit" disabled={submitting} className="btn-primary w-full py-3">
              {submitting ? 'Executing Atomic Transfer...' : 'Confirm & Transfer Money'}
            </button>
          </form>
        </div>
      </div>

      <TransactionReceiptModal transaction={receipt} onClose={() => setReceipt(null)} />
    </AppLayout>
  );
}
