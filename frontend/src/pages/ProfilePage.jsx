import React, { useEffect, useState } from 'react';
import { UserCircle, Lock, LifeBuoy } from 'lucide-react';
import AppLayout from '../components/AppLayout';
import apiClient, { extractError } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { formatDateTime, statusBadgeClass } from '../utils/format';

export default function ProfilePage() {
  const { updateUserFlag } = useAuth();
  const [profile, setProfile] = useState(null);
  const [form, setForm] = useState({ fullName: '', phone: '', address: '' });
  const [pwd, setPwd] = useState({ currentPassword: '', newPassword: '' });
  const [ticket, setTicket] = useState({ subject: '', category: 'ACCOUNT', description: '' });
  const [tickets, setTickets] = useState([]);
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');

  useEffect(() => {
    Promise.all([apiClient.get('/accounts/profile'), apiClient.get('/support/tickets')])
      .then(([pRes, tRes]) => {
        const p = pRes.data.data;
        setProfile(p);
        setForm({ fullName: p.fullName, phone: p.phone, address: p.address });
        setTickets(tRes.data.data || []);
      })
      .catch((err) => setError(extractError(err, 'Failed to load profile')));
  }, []);

  const handleProfileSave = async (e) => {
    e.preventDefault();
    setError('');
    setMessage('');
    try {
      const res = await apiClient.put('/accounts/profile', form);
      setProfile(res.data.data);
      updateUserFlag({ fullName: res.data.data.fullName });
      setMessage('Profile updated successfully.');
    } catch (err) {
      setError(extractError(err, 'Failed to update profile'));
    }
  };

  const handlePasswordChange = async (e) => {
    e.preventDefault();
    setError('');
    setMessage('');
    try {
      await apiClient.post('/auth/change-password', pwd);
      setPwd({ currentPassword: '', newPassword: '' });
      setMessage('Login password updated successfully.');
    } catch (err) {
      setError(extractError(err, 'Password update failed'));
    }
  };

  const handleCreateTicket = async (e) => {
    e.preventDefault();
    setError('');
    setMessage('');
    try {
      const res = await apiClient.post('/support/tickets', ticket);
      setTickets((prev) => [res.data.data, ...prev]);
      setTicket({ subject: '', category: 'ACCOUNT', description: '' });
      setMessage('Support ticket submitted.');
    } catch (err) {
      setError(extractError(err, 'Failed to submit support ticket'));
    }
  };

  return (
    <AppLayout>
      <div className="space-y-6">
        {message && <div className="rounded-xl border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm text-emerald-700 dark:border-emerald-500/30 dark:bg-emerald-500/15 dark:text-emerald-300">{message}</div>}
        {error && <div className="rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700 dark:border-rose-500/30 dark:bg-rose-500/15 dark:text-rose-300">{error}</div>}

        <div className="grid gap-6 lg:grid-cols-2">
          {/* Profile Form */}
          <div className="card">
            <div className="flex items-center gap-2 mb-4">
              <UserCircle className="h-5 w-5 text-bank-blue dark:text-blue-300" />
              <h1 className="text-lg font-bold text-slate-900 dark:text-white">Account Profile & KYC</h1>
            </div>

            {profile && (
              <div className="mb-4 grid grid-cols-2 gap-3 rounded-xl bg-slate-50 p-3.5 text-xs dark:bg-slate-800/70 dark:text-slate-200">
                <div><span className="text-slate-500 dark:text-slate-400 block">Customer ID</span><span className="font-mono font-bold">{profile.customerId}</span></div>
                <div><span className="text-slate-500 dark:text-slate-400 block">KYC Status</span><span className="font-bold text-emerald-700 dark:text-emerald-400">{profile.kycStatus}</span></div>
                <div><span className="text-slate-500 dark:text-slate-400 block">Email</span><span className="font-medium">{profile.email}</span></div>
                <div><span className="text-slate-500 dark:text-slate-400 block">Account No</span><span className="font-mono font-semibold">{profile.primaryAccountNumber}</span></div>
              </div>
            )}

            <form onSubmit={handleProfileSave} className="space-y-3">
              <div>
                <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300 mb-1">Full Name</label>
                <input required value={form.fullName} onChange={(e) => setForm({ ...form, fullName: e.target.value })} className="input-field" />
              </div>
              <div>
                <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300 mb-1">Phone Number</label>
                <input required value={form.phone} onChange={(e) => setForm({ ...form, phone: e.target.value })} className="input-field" />
              </div>
              <div>
                <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300 mb-1">Address</label>
                <input required value={form.address} onChange={(e) => setForm({ ...form, address: e.target.value })} className="input-field" />
              </div>
              <button type="submit" className="btn-primary">Save Profile Changes</button>
            </form>
          </div>

          {/* Change Password */}
          <div className="card h-fit">
            <div className="flex items-center gap-2 mb-4">
              <Lock className="h-5 w-5 text-bank-blue dark:text-blue-300" />
              <h2 className="text-lg font-bold text-slate-900 dark:text-white">Change Login Password</h2>
            </div>
            <form onSubmit={handlePasswordChange} className="space-y-3">
              <div>
                <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300 mb-1">Current Password</label>
                <input type="password" required value={pwd.currentPassword} onChange={(e) => setPwd({ ...pwd, currentPassword: e.target.value })} className="input-field" />
              </div>
              <div>
                <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300 mb-1">New Password (min 8 chars)</label>
                <input type="password" required minLength={8} value={pwd.newPassword} onChange={(e) => setPwd({ ...pwd, newPassword: e.target.value })} className="input-field" />
              </div>
              <button type="submit" className="btn-secondary">Update Password</button>
            </form>
          </div>
        </div>

        {/* Customer Support */}
        <div className="card grid gap-6 lg:grid-cols-5">
          <div className="lg:col-span-2">
            <div className="flex items-center gap-2 mb-3">
              <LifeBuoy className="h-5 w-5 text-bank-blue dark:text-blue-300" />
              <h2 className="text-lg font-bold text-slate-900 dark:text-white">Customer Support</h2>
            </div>
            <form onSubmit={handleCreateTicket} className="space-y-3">
              <input required value={ticket.subject} onChange={(e) => setTicket({ ...ticket, subject: e.target.value })} className="input-field" placeholder="Subject (e.g. Card Limit Query)" />
              <select value={ticket.category} onChange={(e) => setTicket({ ...ticket, category: e.target.value })} className="input-field">
                <option value="ACCOUNT">Account Inquiry</option>
                <option value="TRANSACTION">Transaction Dispute</option>
                <option value="ATM_CARD">ATM Card / PIN</option>
                <option value="GENERAL">General Support</option>
              </select>
              <textarea required rows={3} value={ticket.description} onChange={(e) => setTicket({ ...ticket, description: e.target.value })} className="input-field" placeholder="Describe your issue..." />
              <button type="submit" className="btn-primary">Submit Ticket</button>
            </form>
          </div>

          <div className="lg:col-span-3">
            <h3 className="text-sm font-bold text-slate-800 dark:text-slate-200 mb-3">My Support Requests ({tickets.length})</h3>
            {tickets.length === 0 ? (
              <p className="text-xs text-slate-400 dark:text-slate-500 py-8">No support tickets submitted yet.</p>
            ) : (
              <div className="space-y-3">
                {tickets.map((t) => (
                  <div key={t.id} className="rounded-xl border border-slate-200 p-3.5 text-xs dark:border-slate-700 dark:bg-slate-800/50">
                    <div className="flex items-center justify-between">
                      <span className="font-mono font-bold text-bank-blue dark:text-blue-300">{t.ticketRef}</span>
                      <span className={`rounded-full border px-2 py-0.5 text-[10px] font-bold ${statusBadgeClass(t.status)}`}>{t.status}</span>
                    </div>
                    <p className="mt-1 font-semibold text-slate-900 dark:text-slate-100">{t.subject}</p>
                    <p className="mt-0.5 text-slate-600 dark:text-slate-400">{t.description}</p>
                    {t.adminResponse && (
                      <p className="mt-2 rounded-lg bg-blue-50 p-2 text-blue-900 dark:bg-blue-500/15 dark:text-blue-200"><span className="font-bold">Admin Reply:</span> {t.adminResponse}</p>
                    )}
                    <p className="mt-1 text-[10px] text-slate-400 dark:text-slate-500">{formatDateTime(t.createdAt)}</p>
                  </div>
                ))}
              </div>
            )}
          </div>
        </div>
      </div>
    </AppLayout>
  );
}
