import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import apiClient, { extractError } from '../api/client';
import { useAuth } from '../context/AuthContext';
import SmartBankLogo from '../components/SmartBankLogo';
import ThemeToggle from '../components/ThemeToggle';

export default function RegisterPage() {
  const { saveSession } = useAuth();
  const navigate = useNavigate();
  const [form, setForm] = useState({
    fullName: '',
    email: '',
    phone: '',
    address: '',
    dateOfBirth: '',
    panNumber: '',
    accountType: 'SAVINGS',
    initialDeposit: '5000',
    password: '',
    atmPin: ''
  });
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  const handleChange = (e) => setForm({ ...form, [e.target.name]: e.target.value });

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      const payload = {
        ...form,
        fullName: form.fullName.trim(),
        email: form.email.trim(),
        phone: form.phone.trim(),
        address: form.address.trim(),
        panNumber: form.panNumber ? form.panNumber.trim().toUpperCase() : '',
        dateOfBirth: form.dateOfBirth || null,
        initialDeposit: form.initialDeposit ? Number(form.initialDeposit) : 0
      };
      const res = await apiClient.post('/auth/register', payload);
      saveSession(res.data.data);
      navigate('/dashboard');
    } catch (err) {
      setError(extractError(err, 'Registration failed'));
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="min-h-screen bg-slate-50 transition-colors duration-200 dark:bg-slate-950 flex flex-col justify-center py-10 px-4">
      <div className="mx-auto w-full max-w-2xl">
        <div className="mb-6 flex items-center justify-between gap-3">
          <Link to="/"><SmartBankLogo /></Link>
          <div className="flex items-center gap-3">
            <ThemeToggle compact />
            <Link to="/login" className="text-sm font-semibold text-bank-blue hover:underline dark:text-blue-300">
              Already registered? Sign In
            </Link>
          </div>
        </div>

        <div className="card">
          <h1 className="text-2xl font-extrabold text-slate-900 dark:text-white">Open Your SmartBank Account</h1>
          <p className="mt-1 text-sm text-slate-500 dark:text-slate-400">
            Instant digital onboarding with a unique 12-digit account number and virtual ATM card.
          </p>

          {error && (
            <div className="mt-4 rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700 dark:border-rose-500/30 dark:bg-rose-500/15 dark:text-rose-300">
              {error}
            </div>
          )}

          <form onSubmit={handleSubmit} className="mt-6 grid gap-4 sm:grid-cols-2">
            <div className="sm:col-span-2">
              <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300 mb-1">Full Name *</label>
              <input name="fullName" required value={form.fullName} onChange={handleChange} className="input-field" placeholder="e.g. Ananya Deshmukh" />
            </div>

            <div>
              <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300 mb-1">Email Address *</label>
              <input name="email" type="email" required value={form.email} onChange={handleChange} className="input-field" placeholder="ananya@example.com" />
            </div>

            <div>
              <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300 mb-1">Mobile Number *</label>
              <input name="phone" required pattern="[0-9]{10,15}" value={form.phone} onChange={handleChange} className="input-field" placeholder="9876543210" />
            </div>

            <div className="sm:col-span-2">
              <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300 mb-1">Residential Address *</label>
              <input name="address" required value={form.address} onChange={handleChange} className="input-field" placeholder="Street, City, State" />
            </div>

            <div>
              <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300 mb-1">Date of Birth</label>
              <input name="dateOfBirth" type="date" value={form.dateOfBirth} onChange={handleChange} className="input-field" />
            </div>

            <div>
              <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300 mb-1">PAN Number (Optional)</label>
              <input name="panNumber" value={form.panNumber} onChange={handleChange} className="input-field uppercase" placeholder="ABCDE1234F" />
            </div>

            <div>
              <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300 mb-1">Account Type *</label>
              <select name="accountType" value={form.accountType} onChange={handleChange} className="input-field">
                <option value="SAVINGS">Savings Account</option>
                <option value="CURRENT">Current Account</option>
                <option value="SALARY">Salary Account</option>
              </select>
            </div>

            <div>
              <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300 mb-1">Opening Deposit (INR)</label>
              <input name="initialDeposit" type="number" min="0" max="500000" step="0.01" value={form.initialDeposit} onChange={handleChange} className="input-field" />
            </div>

            <div>
              <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300 mb-1">Login Password (min 8 chars) *</label>
              <input name="password" type="password" required minLength={8} value={form.password} onChange={handleChange} className="input-field" placeholder="••••••••" />
            </div>

            <div>
              <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300 mb-1">4-Digit ATM PIN (Optional)</label>
              <input name="atmPin" type="password" pattern="^$|^[0-9]{4}$" maxLength={4} value={form.atmPin} onChange={handleChange} className="input-field" placeholder="1234" />
            </div>

            <div className="sm:col-span-2 pt-2">
              <button type="submit" disabled={loading} className="btn-primary w-full py-3">
                {loading ? 'Creating SmartBank Account...' : 'Create Digital Banking Account'}
              </button>
            </div>
          </form>
        </div>
      </div>
    </div>
  );
}
