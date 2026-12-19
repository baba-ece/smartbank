import React, { useEffect, useState } from 'react';
import { KeyRound, CreditCard, ShieldAlert } from 'lucide-react';
import AppLayout from '../components/AppLayout';
import apiClient, { extractError } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { statusBadgeClass } from '../utils/format';

export default function PinManagementPage() {
  const { updateUserFlag } = useAuth();
  const [card, setCard] = useState(null);
  const [password, setPassword] = useState('');
  const [currentPin, setCurrentPin] = useState('');
  const [newPin, setNewPin] = useState('');
  const [confirmPin, setConfirmPin] = useState('');
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  const loadStatus = () => {
    apiClient.get('/pin/status')
      .then((res) => setCard(res.data.data))
      .catch((err) => setError(extractError(err, 'Unable to load card status')))
      .finally(() => setLoading(false));
  };

  useEffect(() => { loadStatus(); }, []);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setSuccess('');
    if (newPin !== confirmPin) {
      setError('New PIN and Confirm PIN do not match');
      return;
    }
    setSubmitting(true);
    try {
      if (card?.pinSet) {
        await apiClient.put('/pin/change', { currentPin, newPin });
        setSuccess('ATM PIN changed successfully.');
      } else {
        await apiClient.post('/pin/set', { password, newPin });
        setSuccess('Initial 4-digit ATM PIN activated.');
        updateUserFlag({ pinSet: true });
      }
      setPassword('');
      setCurrentPin('');
      setNewPin('');
      setConfirmPin('');
      loadStatus();
    } catch (err) {
      setError(extractError(err, 'PIN update failed'));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <AppLayout>
      <div className="max-w-3xl mx-auto grid gap-6 md:grid-cols-2">
        <div className="space-y-4">
          <div className="rounded-3xl bg-gradient-to-br from-slate-900 via-bank-navy to-bank-blue p-6 text-white shadow-lg">
            <div className="flex items-center justify-between">
              <span className="text-xs font-bold uppercase tracking-widest text-amber-400">SmartBank Debit Card</span>
              <CreditCard className="h-6 w-6 text-amber-400" />
            </div>
            <p className="mt-7 font-mono text-lg tracking-widest">{card?.maskedCardNumber || 'XXXX XXXX XXXX XXXX'}</p>
            <div className="mt-6 flex items-center justify-between text-xs">
              <div>
                <p className="text-blue-200">Card Holder</p>
                <p className="font-semibold">{card?.cardHolderName || '-'}</p>
              </div>
              <div>
                <p className="text-blue-200">Expires</p>
                <p className="font-mono font-semibold">{card?.expiryDate || '-'}</p>
              </div>
            </div>
          </div>

          {card && (
            <div className="card space-y-2 text-xs">
              <div className="flex justify-between">
                <span className="text-slate-500 dark:text-slate-400">Card Status</span>
                <span className={`rounded-full border px-2 py-0.5 font-bold ${statusBadgeClass(card.cardStatus)}`}>
                  {card.cardStatus}
                </span>
              </div>
              <div className="flex justify-between">
                <span className="text-slate-500 dark:text-slate-400">PIN Configured</span>
                <span className="font-semibold text-slate-900 dark:text-slate-100">{card.pinSet ? 'Yes (BCrypt Encrypted)' : 'Not Yet Set'}</span>
              </div>
              <div className="flex justify-between">
                <span className="text-slate-500 dark:text-slate-400">Failed PIN Attempts</span>
                <span className="font-semibold text-slate-900 dark:text-slate-100">{card.failedPinAttempts} / 3</span>
              </div>
              {card.pinLockedUntil && (
                <div className="flex items-center gap-2 rounded-xl bg-rose-50 p-2.5 text-rose-700 font-medium dark:bg-rose-500/15 dark:text-rose-300">
                  <ShieldAlert className="h-4 w-4" /> Locked until {new Date(card.pinLockedUntil).toLocaleTimeString()}
                </div>
              )}
            </div>
          )}
        </div>

        <div className="card">
          <div className="flex items-center gap-2 mb-4">
            <KeyRound className="h-5 w-5 text-bank-blue dark:text-blue-300" />
            <h1 className="text-lg font-bold text-slate-900 dark:text-white">
              {loading ? 'Loading...' : card?.pinSet ? 'Change ATM PIN' : 'Set Initial ATM PIN'}
            </h1>
          </div>

          {error && <div className="mb-3 rounded-xl border border-rose-200 bg-rose-50 p-3 text-xs text-rose-700 dark:border-rose-500/30 dark:bg-rose-500/15 dark:text-rose-300">{error}</div>}
          {success && <div className="mb-3 rounded-xl border border-emerald-200 bg-emerald-50 p-3 text-xs text-emerald-700 dark:border-emerald-500/30 dark:bg-emerald-500/15 dark:text-emerald-300">{success}</div>}

          <form onSubmit={handleSubmit} className="space-y-4">
            {card?.pinSet ? (
              <div>
                <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300 mb-1">Current 4-Digit PIN *</label>
                <input
                  type="password"
                  required
                  pattern="[0-9]{4}"
                  maxLength={4}
                  value={currentPin}
                  onChange={(e) => setCurrentPin(e.target.value)}
                  className="input-field"
                  placeholder="••••"
                />
              </div>
            ) : (
              <div>
                <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300 mb-1">Account Login Password *</label>
                <input
                  type="password"
                  required
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  className="input-field"
                  placeholder="Verify your login password"
                />
              </div>
            )}

            <div>
              <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300 mb-1">New 4-Digit PIN *</label>
              <input
                type="password"
                required
                pattern="[0-9]{4}"
                maxLength={4}
                value={newPin}
                onChange={(e) => setNewPin(e.target.value)}
                className="input-field"
                placeholder="••••"
              />
            </div>

            <div>
              <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300 mb-1">Confirm New 4-Digit PIN *</label>
              <input
                type="password"
                required
                pattern="[0-9]{4}"
                maxLength={4}
                value={confirmPin}
                onChange={(e) => setConfirmPin(e.target.value)}
                className="input-field"
                placeholder="••••"
              />
            </div>

            <button type="submit" disabled={submitting || loading} className="btn-primary w-full py-2.5">
              {submitting ? 'Saving PIN...' : card?.pinSet ? 'Update ATM PIN' : 'Activate ATM PIN'}
            </button>
          </form>
        </div>
      </div>
    </AppLayout>
  );
}
