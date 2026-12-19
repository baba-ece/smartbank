import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  ShieldCheck, ArrowRight, MonitorSmartphone, Zap, Lock,
  BarChart3, CreditCard, BellRing
} from 'lucide-react';
import SmartBankLogo from '../components/SmartBankLogo';
import ThemeToggle from '../components/ThemeToggle';
import apiClient from '../api/client';

export default function LandingPage() {
  const [announcements, setAnnouncements] = useState([]);

  useEffect(() => {
    apiClient.get('/announcements')
      .then((res) => setAnnouncements(res.data?.data || []))
      .catch(() => setAnnouncements([]));
  }, []);

  const features = [
    {
      icon: Zap,
      title: 'Instant Fund Transfers',
      desc: 'Atomic account-to-account transfers with beneficiary verification and duplicate prevention.'
    },
    {
      icon: MonitorSmartphone,
      title: 'Virtual ATM Machine Mode',
      desc: 'Interactive physical ATM terminal simulation with PIN validation, cash withdrawal, and mini receipts.'
    },
    {
      icon: Lock,
      title: 'Bank-Grade Security',
      desc: 'BCrypt password & PIN hashing, JWT session revocation, PIN lockout, and audit trails.'
    },
    {
      icon: BarChart3,
      title: 'Smart Analytics & Statements',
      desc: 'Monthly income vs expense charts, searchable transaction ledger, and CSV/PDF downloads.'
    }
  ];

  return (
    <div className="min-h-screen bg-slate-50 transition-colors duration-200 dark:bg-slate-950 flex flex-col">
      {/* Navbar */}
      <header className="sticky top-0 z-30 border-b border-slate-200/80 bg-white/90 backdrop-blur transition-colors duration-200 dark:border-slate-800 dark:bg-slate-900/90">
        <div className="mx-auto flex max-w-7xl items-center justify-between px-4 py-3.5 sm:px-8">
          <SmartBankLogo />
          <div className="flex items-center gap-2.5 sm:gap-3">
            <ThemeToggle />
            <Link to="/atm" className="hidden sm:inline-flex items-center gap-1.5 rounded-xl border border-amber-300 bg-amber-50 px-3.5 py-2 text-xs font-bold text-amber-800 hover:bg-amber-100 dark:border-amber-400/40 dark:bg-amber-500/15 dark:text-amber-300 dark:hover:bg-amber-500/25">
              <MonitorSmartphone className="h-4 w-4" /> ATM Kiosk
            </Link>
            <Link to="/admin/login" className="hidden md:inline-flex text-sm font-semibold text-slate-600 hover:text-bank-blue px-3 py-2 dark:text-slate-300 dark:hover:text-blue-300">
              Admin Portal
            </Link>
            <Link to="/login" className="btn-secondary">Sign In</Link>
            <Link to="/register" className="btn-primary">Open Account</Link>
          </div>
        </div>
      </header>

      {/* Hero */}
      <section className="relative overflow-hidden bg-gradient-to-br from-bank-navy via-bank-blue to-blue-800 text-white">
        <div className="mx-auto grid max-w-7xl gap-12 px-4 py-16 sm:px-8 lg:grid-cols-2 lg:items-center lg:py-24">
          <div className="space-y-6">
            <div className="inline-flex items-center gap-2 rounded-full bg-white/10 px-4 py-1.5 text-xs font-semibold text-amber-300 ring-1 ring-amber-400/30">
              <ShieldCheck className="h-4 w-4" /> Next-Gen Digital Banking & ATM Ecosystem
            </div>
            <h1 className="text-4xl font-extrabold tracking-tight sm:text-5xl leading-tight">
              Banking Reimagined with <span className="text-amber-400">SmartBank</span>
            </h1>
            <p className="text-base text-blue-100 sm:text-lg max-w-xl leading-relaxed">
              Experience seamless digital banking inspired by modern unified banking apps — manage accounts, verify beneficiaries, execute atomic transfers, download PDF statements, or step up to our Virtual ATM.
            </p>
            <div className="flex flex-wrap gap-3 pt-2">
              <Link to="/register" className="btn-gold">
                Open Digital Account <ArrowRight className="h-4 w-4" />
              </Link>
              <Link to="/login" className="inline-flex items-center gap-2 rounded-xl bg-white/10 px-5 py-2.5 text-sm font-semibold text-white ring-1 ring-white/25 hover:bg-white/20 transition">
                Customer Login
              </Link>
              <Link to="/atm" className="inline-flex items-center gap-2 rounded-xl bg-slate-950/40 px-5 py-2.5 text-sm font-semibold text-amber-300 ring-1 ring-amber-400/40 hover:bg-slate-950/60 transition">
                <MonitorSmartphone className="h-4 w-4" /> Launch Virtual ATM
              </Link>
            </div>
          </div>

          {/* Preview Card */}
          <div className="relative">
            <div className="rounded-3xl bg-gradient-to-br from-slate-900 via-bank-navy to-blue-950 p-7 shadow-2xl ring-1 ring-white/15">
              <div className="flex items-center justify-between">
                <span className="text-xs font-bold uppercase tracking-widest text-amber-400">SmartBank Platinum</span>
                <CreditCard className="h-6 w-6 text-amber-400" />
              </div>
              <p className="mt-6 text-xs text-blue-200">Available Savings Balance</p>
              <p className="mt-1 text-3xl font-extrabold tracking-tight text-white">₹ 1,25,400.00</p>
              <div className="mt-8 flex items-center justify-between border-t border-white/10 pt-4 text-xs text-blue-200">
                <div>
                  <p className="text-[10px] uppercase text-blue-300">Account No</p>
                  <p className="font-mono font-semibold text-white">XXXX XXXX 1001</p>
                </div>
                <div>
                  <p className="text-[10px] uppercase text-blue-300">IFSC</p>
                  <p className="font-mono font-semibold text-white">SMRT0001001</p>
                </div>
                <span className="rounded-full bg-emerald-400/20 px-2.5 py-1 text-[10px] font-bold text-emerald-300">ACTIVE</span>
              </div>
            </div>
          </div>
        </div>
      </section>

      {/* Live Announcements from MySQL */}
      {announcements.length > 0 && (
        <section className="border-b border-slate-200 bg-amber-50/70 dark:border-slate-800 dark:bg-amber-500/10">
          <div className="mx-auto max-w-7xl px-4 py-4 sm:px-8 flex flex-wrap items-center gap-4">
            <span className="inline-flex items-center gap-1.5 rounded-lg bg-amber-500 px-2.5 py-1 text-xs font-bold text-slate-950">
              <BellRing className="h-3.5 w-3.5" /> Bank Notice
            </span>
            <div className="flex-1 text-sm text-slate-700 dark:text-slate-200">
              <span className="font-semibold text-slate-900 dark:text-white">{announcements[0].title}:</span> {announcements[0].content}
            </div>
          </div>
        </section>
      )}

      {/* Features */}
      <section className="mx-auto max-w-7xl px-4 py-16 sm:px-8 flex-1">
        <div className="text-center max-w-2xl mx-auto mb-12">
          <h2 className="text-2xl font-extrabold text-slate-900 dark:text-white sm:text-3xl">Complete Digital Banking Suite</h2>
          <p className="mt-2 text-sm text-slate-600 dark:text-slate-400">
            Built on Spring Boot, Spring Security, MySQL, and React with transactional consistency.
          </p>
        </div>

        <div className="grid gap-6 sm:grid-cols-2 lg:grid-cols-4">
          {features.map((f) => {
            const Icon = f.icon;
            return (
              <div key={f.title} className="card hover:shadow-md">
                <div className="mb-4 inline-flex rounded-xl bg-bank-sky p-3 text-bank-blue dark:bg-blue-500/15 dark:text-blue-300">
                  <Icon className="h-5 w-5" />
                </div>
                <h3 className="text-base font-bold text-slate-900 dark:text-white">{f.title}</h3>
                <p className="mt-2 text-sm text-slate-600 dark:text-slate-400 leading-relaxed">{f.desc}</p>
              </div>
            );
          })}
        </div>
      </section>

      <footer className="border-t border-slate-200 bg-white py-6 text-center text-xs text-slate-500 transition-colors duration-200 dark:border-slate-800 dark:bg-slate-900 dark:text-slate-400">
        SmartBank Digital Banking & ATM Simulation System • Educational Full-Stack Architecture Project
      </footer>
    </div>
  );
}
