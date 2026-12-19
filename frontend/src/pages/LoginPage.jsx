import React, { useState } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import { KeyRound, ShieldCheck, ArrowRight } from 'lucide-react';
import apiClient, { extractError } from '../api/client';
import { useAuth } from '../context/AuthContext';
import SmartBankLogo from '../components/SmartBankLogo';

export default function LoginPage({ adminMode = false }) {
  const { saveSession } = useAuth();
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const expired = searchParams.get('expired') === '1';

  const [identifier, setIdentifier] = useState('');
  const [password, setPassword] = useState('');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  // Forgot password modal state
  const [showForgot, setShowForgot] = useState(false);
  const [resetIdentifier, setResetIdentifier] = useState('');
  const [simToken, setSimToken] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [resetMsg, setResetMsg] = useState('');

  const handleLogin = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      const res = await apiClient.post('/auth/login', { identifier: identifier.trim(), password });
      const data = res.data.data;
      if (adminMode && data.role !== 'ADMIN') {
        setError('This portal is restricted to Admin accounts. Please use Customer Login.');
        setLoading(false);
        return;
      }
      saveSession(data);
      navigate(data.role === 'ADMIN' ? '/admin' : '/dashboard');
    } catch (err) {
      setError(extractError(err, 'Invalid credentials'));
    } finally {
      setLoading(false);
    }
  };

  const handleForgotRequest = async (e) => {
    e.preventDefault();
    setResetMsg('');
    setError('');
    try {
      const res = await apiClient.post('/auth/forgot-password', { identifier: resetIdentifier });
      setSimToken(res.data.data.simulationResetToken);
      setResetMsg(res.data.data.message);
    } catch (err) {
      setError(extractError(err, 'Unable to generate reset token'));
    }
  };

  const handleResetPassword = async (e) => {
    e.preventDefault();
    setError('');
    try {
      await apiClient.post('/auth/reset-password', { token: simToken, newPassword });
      setShowForgot(false);
      setSimToken('');
      setNewPassword('');
      setResetMsg('');
      alert('Password reset successful! You can now sign in with your new password.');
    } catch (err) {
      setError(extractError(err, 'Password reset failed'));
    }
  };

  return (
    <div className="min-h-screen bg-slate-50 flex flex-col justify-center py-12 px-4">
      <div className="mx-auto w-full max-w-md">
        <div className="mb-6 flex items-center justify-between">
          <Link to="/"><SmartBankLogo /></Link>
          <Link
            to={adminMode ? '/login' : '/admin/login'}
            className="text-xs font-semibold text-bank-blue hover:underline"
          >
            {adminMode ? 'Customer Login' : 'Admin Portal'}
          </Link>
        </div>

        <div className="card">
          <div className="flex items-center gap-2 text-bank-blue mb-2">
            {adminMode ? <ShieldCheck className="h-5 w-5 text-amber-500" /> : <KeyRound className="h-5 w-5" />}
            <span className="text-xs font-bold uppercase tracking-wider">
              {adminMode ? 'Administrator Access' : 'Customer Internet Banking'}
            </span>
          </div>
          <h1 className="text-2xl font-extrabold text-slate-900">
            {adminMode ? 'Admin Sign In' : 'Sign In to SmartBank'}
          </h1>
          <p className="mt-1 text-sm text-slate-500">
            {adminMode
              ? 'Use your Employee ID or Admin Email to monitor operations.'
              : 'Enter your Account Number, Customer ID (e.g. SB100001), or Email.'}
          </p>

          {expired && (
            <div className="mt-4 rounded-xl border border-amber-200 bg-amber-50 px-4 py-2.5 text-xs font-medium text-amber-800">
              Your session has expired. Please sign in again.
            </div>
          )}

          {error && (
            <div className="mt-4 rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">
              {error}
            </div>
          )}

          {!showForgot ? (
            <form onSubmit={handleLogin} className="mt-5 space-y-4">
              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">
                  {adminMode ? 'Employee ID / Email' : 'Account No / Customer ID / Email'}
                </label>
                <input
                  required
                  value={identifier}
                  onChange={(e) => setIdentifier(e.target.value)}
                  className="input-field"
                  placeholder={adminMode ? 'ADMIN001' : 'SB100001 or 401100001001'}
                />
              </div>

              <div>
                <div className="flex items-center justify-between mb-1">
                  <label className="block text-xs font-semibold text-slate-700">Password</label>
                  {!adminMode && (
                    <button
                      type="button"
                      onClick={() => { setShowForgot(true); setError(''); }}
                      className="text-xs font-semibold text-bank-blue hover:underline"
                    >
                      Forgot Password?
                    </button>
                  )}
                </div>
                <input
                  type="password"
                  required
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  className="input-field"
                  placeholder="••••••••"
                />
              </div>

              <button type="submit" disabled={loading} className="btn-primary w-full py-3">
                {loading ? 'Authenticating...' : <>Sign In <ArrowRight className="h-4 w-4" /></>}
              </button>
            </form>
          ) : (
            <div className="mt-5 space-y-4">
              <div className="flex items-center justify-between">
                <h2 className="text-sm font-bold text-slate-900">Forgot Password Recovery</h2>
                <button onClick={() => setShowForgot(false)} className="text-xs text-slate-500 hover:underline">
                  Back to Login
                </button>
              </div>

              {!simToken ? (
                <form onSubmit={handleForgotRequest} className="space-y-3">
                  <input
                    required
                    value={resetIdentifier}
                    onChange={(e) => setResetIdentifier(e.target.value)}
                    className="input-field"
                    placeholder="Enter Email, Customer ID, or Account No"
                  />
                  <button type="submit" className="btn-primary w-full">Generate Reset Token</button>
                </form>
              ) : (
                <form onSubmit={handleResetPassword} className="space-y-3">
                  <div className="rounded-xl bg-blue-50 border border-blue-200 p-3 text-xs text-blue-900">
                    <p className="font-semibold">{resetMsg}</p>
                    <p className="mt-1 font-mono break-all">Token: {simToken}</p>
                  </div>
                  <input
                    type="password"
                    required
                    minLength={8}
                    value={newPassword}
                    onChange={(e) => setNewPassword(e.target.value)}
                    className="input-field"
                    placeholder="Enter new password (min 8 chars)"
                  />
                  <button type="submit" className="btn-primary w-full">Confirm Password Reset</button>
                </form>
              )}
            </div>
          )}

          {/* Demo Credentials Helper */}
          <div className="mt-6 rounded-xl bg-slate-50 border border-slate-200 p-3.5 text-xs text-slate-600">
            <p className="font-bold text-slate-800 mb-1.5">Seeded Demo Credentials:</p>
            {adminMode ? (
              <button
                type="button"
                onClick={() => { setIdentifier('ADMIN001'); setPassword('Admin@123'); }}
                className="text-left hover:text-bank-blue font-medium"
              >
                Admin: <span className="font-mono">ADMIN001</span> / <span className="font-mono">Admin@123</span> (click to fill)
              </button>
            ) : (
              <div className="space-y-1">
                <button
                  type="button"
                  onClick={() => { setIdentifier('SB100001'); setPassword('Customer@123'); }}
                  className="block text-left hover:text-bank-blue font-medium"
                >
                  Customer 1: <span className="font-mono">SB100001</span> / <span className="font-mono">Customer@123</span> (PIN: 1234)
                </button>
                <button
                  type="button"
                  onClick={() => { setIdentifier('SB100002'); setPassword('Customer@123'); }}
                  className="block text-left hover:text-bank-blue font-medium"
                >
                  Customer 2: <span className="font-mono">SB100002</span> / <span className="font-mono">Customer@123</span> (PIN: 4321)
                </button>
              </div>
            )}
          </div>

          {!adminMode && (
            <p className="mt-5 text-center text-xs text-slate-500">
              New to SmartBank?{' '}
              <Link to="/register" className="font-semibold text-bank-blue hover:underline">
                Open an Account
              </Link>
            </p>
          )}
        </div>
      </div>
    </div>
  );
}
