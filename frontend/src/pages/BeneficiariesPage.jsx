import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Users, Plus, Trash2, ArrowRight } from 'lucide-react';
import AppLayout from '../components/AppLayout';
import apiClient, { extractError } from '../api/client';

export default function BeneficiariesPage() {
  const [list, setList] = useState([]);
  const [form, setForm] = useState({ beneficiaryName: '', accountNumber: '', bankName: 'SmartBank', ifscCode: 'SMRT0001001', nickname: '' });
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  const load = () => {
    apiClient.get('/beneficiaries')
      .then((res) => setList(res.data.data || []))
      .catch((err) => setError(extractError(err, 'Failed to load beneficiaries')))
      .finally(() => setLoading(false));
  };

  useEffect(() => { load(); }, []);

  const handleAdd = async (e) => {
    e.preventDefault();
    setError('');
    setSuccess('');
    setSubmitting(true);
    try {
      await apiClient.post('/beneficiaries', form);
      setForm({ beneficiaryName: '', accountNumber: '', bankName: 'SmartBank', ifscCode: 'SMRT0001001', nickname: '' });
      setSuccess('Beneficiary verified and added.');
      load();
    } catch (err) {
      setError(extractError(err, 'Failed to add beneficiary'));
    } finally {
      setSubmitting(false);
    }
  };

  const handleRemove = async (id) => {
    setError('');
    try {
      await apiClient.delete(`/beneficiaries/${id}`);
      setList((prev) => prev.filter((item) => item.id !== id));
    } catch (err) {
      setError(extractError(err, 'Failed to remove beneficiary'));
    }
  };

  return (
    <AppLayout>
      <div className="grid gap-6 lg:grid-cols-5">
        <div className="card lg:col-span-2 h-fit">
          <div className="flex items-center gap-2 mb-4">
            <Plus className="h-5 w-5 text-bank-blue dark:text-blue-300" />
            <h2 className="text-lg font-bold text-slate-900 dark:text-white">Add Beneficiary</h2>
          </div>

          {error && <div className="mb-3 rounded-xl border border-rose-200 bg-rose-50 p-3 text-xs text-rose-700 dark:border-rose-500/30 dark:bg-rose-500/15 dark:text-rose-300">{error}</div>}
          {success && <div className="mb-3 rounded-xl border border-emerald-200 bg-emerald-50 p-3 text-xs text-emerald-700 dark:border-emerald-500/30 dark:bg-emerald-500/15 dark:text-emerald-300">{success}</div>}

          <form onSubmit={handleAdd} className="space-y-3">
            <div>
              <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300 mb-1">SmartBank Account Number *</label>
              <input
                required
                value={form.accountNumber}
                onChange={(e) => setForm({ ...form, accountNumber: e.target.value })}
                className="input-field font-mono"
                placeholder="401100001002"
              />
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300 mb-1">Account Holder Name *</label>
              <input
                required
                value={form.beneficiaryName}
                onChange={(e) => setForm({ ...form, beneficiaryName: e.target.value })}
                className="input-field"
                placeholder="Priya Nair"
              />
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300 mb-1">Nickname (Optional)</label>
              <input
                value={form.nickname}
                onChange={(e) => setForm({ ...form, nickname: e.target.value })}
                className="input-field"
                placeholder="e.g. Sister / Landlord"
              />
            </div>
            <button type="submit" disabled={submitting} className="btn-primary w-full">
              {submitting ? 'Verifying & Saving...' : 'Save Beneficiary'}
            </button>
          </form>
        </div>

        <div className="card lg:col-span-3">
          <div className="flex items-center gap-2 mb-4">
            <Users className="h-5 w-5 text-bank-blue dark:text-blue-300" />
            <h1 className="text-lg font-bold text-slate-900 dark:text-white">Saved Beneficiaries ({list.length})</h1>
          </div>

          {loading ? (
            <p className="py-10 text-center text-sm text-slate-400 dark:text-slate-500">Loading beneficiaries...</p>
          ) : list.length === 0 ? (
            <p className="py-10 text-center text-sm text-slate-400 dark:text-slate-500">No beneficiaries added yet.</p>
          ) : (
            <div className="space-y-3">
              {list.map((b) => (
                <div key={b.id} className="flex flex-wrap items-center justify-between gap-3 rounded-xl border border-slate-200 p-4 dark:border-slate-700 dark:bg-slate-800/50">
                  <div>
                    <p className="text-sm font-bold text-slate-900 dark:text-slate-100">
                      {b.beneficiaryName} {b.nickname && <span className="text-xs font-normal text-slate-500 dark:text-slate-400">({b.nickname})</span>}
                    </p>
                    <p className="font-mono text-xs text-slate-600 dark:text-slate-400">{b.accountNumber} • {b.ifscCode}</p>
                  </div>
                  <div className="flex items-center gap-2">
                    <Link to={`/transfer?to=${b.accountNumber}`} className="btn-secondary py-1.5 px-3 text-xs">
                      Transfer <ArrowRight className="h-3.5 w-3.5" />
                    </Link>
                    <button
                      onClick={() => handleRemove(b.id)}
                      className="rounded-xl border border-rose-200 p-2 text-rose-600 hover:bg-rose-50 dark:border-rose-500/40 dark:text-rose-400 dark:hover:bg-rose-500/15"
                      title="Remove Beneficiary"
                    >
                      <Trash2 className="h-4 w-4" />
                    </button>
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>
      </div>
    </AppLayout>
  );
}
