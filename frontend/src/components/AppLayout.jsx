import React, { useState } from 'react';
import { NavLink, useNavigate } from 'react-router-dom';
import {
  LayoutDashboard, Wallet, ArrowLeftRight, ArrowDownCircle, ArrowUpCircle,
  FileText, History, Users, KeyRound, Bell, UserCircle, LogOut, Menu, X,
  MonitorSmartphone, ShieldCheck, Activity
} from 'lucide-react';
import SmartBankLogo from './SmartBankLogo';
import ThemeToggle from './ThemeToggle';
import { useAuth } from '../context/AuthContext';

const CUSTOMER_NAV = [
  { to: '/dashboard', label: 'Dashboard', icon: LayoutDashboard },
  { to: '/balance', label: 'Balance Enquiry', icon: Wallet },
  { to: '/transfer', label: 'Fund Transfer', icon: ArrowLeftRight },
  { to: '/deposit', label: 'Cash Deposit', icon: ArrowDownCircle },
  { to: '/withdraw', label: 'Cash Withdrawal', icon: ArrowUpCircle },
  { to: '/beneficiaries', label: 'Beneficiaries', icon: Users },
  { to: '/mini-statement', label: 'Mini Statement', icon: FileText },
  { to: '/transactions', label: 'Transaction History', icon: History },
  { to: '/pin', label: 'ATM PIN', icon: KeyRound },
  { to: '/notifications', label: 'Notifications', icon: Bell },
  { to: '/profile', label: 'Profile & Support', icon: UserCircle }
];

const ADMIN_NAV = [
  { to: '/admin', label: 'Admin Dashboard', icon: ShieldCheck, end: true },
  { to: '/admin/customers', label: 'Customer Accounts', icon: Users },
  { to: '/admin/transactions', label: 'Txn & Audit Monitor', icon: Activity }
];

export default function AppLayout({ children, unreadCount = 0 }) {
  const { user, isAdmin, logout } = useAuth();
  const navigate = useNavigate();
  const [sidebarOpen, setSidebarOpen] = useState(false);

  const navItems = isAdmin ? ADMIN_NAV : CUSTOMER_NAV;

  const handleLogout = async () => {
    await logout();
    navigate(isAdmin ? '/admin/login' : '/login');
  };

  return (
    <div className="min-h-screen bg-slate-50 transition-colors duration-200 dark:bg-slate-950 flex">
      {/* Mobile overlay */}
      {sidebarOpen && (
        <div
          className="fixed inset-0 z-30 bg-slate-900/50 lg:hidden"
          onClick={() => setSidebarOpen(false)}
        />
      )}

      {/* Sidebar */}
      <aside
        className={`fixed inset-y-0 left-0 z-40 w-64 transform bg-gradient-to-b from-bank-navy via-[#0B2D6B] to-[#081F4A] text-white transition-transform duration-200 lg:static lg:translate-x-0 flex flex-col ${
          sidebarOpen ? 'translate-x-0' : '-translate-x-full'
        }`}
      >
        <div className="flex items-center justify-between px-5 py-5 border-b border-white/10">
          <SmartBankLogo light />
          <button className="lg:hidden text-white/80" onClick={() => setSidebarOpen(false)}>
            <X className="h-5 w-5" />
          </button>
        </div>

        <nav className="flex-1 overflow-y-auto px-3 py-4 space-y-1">
          {navItems.map((item) => {
            const Icon = item.icon;
            return (
              <NavLink
                key={item.to}
                to={item.to}
                end={item.end}
                onClick={() => setSidebarOpen(false)}
                className={({ isActive }) =>
                  `flex items-center justify-between rounded-xl px-3.5 py-2.5 text-sm font-medium transition-all ${
                    isActive
                      ? 'bg-white/15 text-white shadow-sm ring-1 ring-amber-400/40'
                      : 'text-blue-100/80 hover:bg-white/10 hover:text-white'
                  }`
                }
              >
                <span className="flex items-center gap-3">
                  <Icon className="h-4 w-4 text-amber-400" />
                  {item.label}
                </span>
                {item.to === '/notifications' && unreadCount > 0 && (
                  <span className="rounded-full bg-amber-400 px-2 py-0.5 text-[10px] font-bold text-slate-950">
                    {unreadCount}
                  </span>
                )}
              </NavLink>
            );
          })}

          {!isAdmin && (
            <NavLink
              to="/atm"
              onClick={() => setSidebarOpen(false)}
              className="mt-3 flex items-center gap-3 rounded-xl bg-amber-400/15 px-3.5 py-2.5 text-sm font-semibold text-amber-300 ring-1 ring-amber-400/30 hover:bg-amber-400/25 transition"
            >
              <MonitorSmartphone className="h-4 w-4" />
              ATM Simulation Mode
            </NavLink>
          )}
        </nav>

        <div className="border-t border-white/10 p-4">
          <div className="mb-3 rounded-xl bg-white/5 px-3 py-2.5">
            <p className="truncate text-sm font-semibold text-white">{user?.fullName}</p>
            <p className="truncate text-xs text-blue-200">{user?.customerId} • {user?.role}</p>
          </div>
          <button
            onClick={handleLogout}
            className="flex w-full items-center justify-center gap-2 rounded-xl bg-white/10 px-3 py-2 text-sm font-semibold text-white hover:bg-rose-500/80 transition"
          >
            <LogOut className="h-4 w-4" /> Sign Out
          </button>
        </div>
      </aside>

      {/* Main Content */}
      <div className="flex-1 flex flex-col min-w-0">
        <header className="sticky top-0 z-20 flex items-center justify-between border-b border-slate-200 bg-white/90 px-4 py-3.5 backdrop-blur transition-colors duration-200 dark:border-slate-800 dark:bg-slate-900/90 sm:px-8">
          <div className="flex items-center gap-3">
            <button
              onClick={() => setSidebarOpen(true)}
              className="rounded-lg border border-slate-200 p-2 text-slate-600 lg:hidden dark:border-slate-700 dark:text-slate-300 dark:hover:bg-slate-800"
            >
              <Menu className="h-5 w-5" />
            </button>
            <div>
              <h1 className="text-sm font-semibold text-slate-500 dark:text-slate-400">
                {isAdmin ? 'SmartBank Operations Console' : 'Welcome back,'}
              </h1>
              <p className="text-base font-bold text-slate-900 dark:text-white">{user?.fullName}</p>
            </div>
          </div>

          <div className="flex items-center gap-2.5 sm:gap-3">
            <ThemeToggle />
            {!isAdmin && (
              <>
                <NavLink
                  to="/atm"
                  className="hidden sm:inline-flex items-center gap-1.5 rounded-xl border border-amber-300 bg-amber-50 px-3 py-1.5 text-xs font-bold text-amber-800 hover:bg-amber-100 transition dark:border-amber-400/40 dark:bg-amber-500/15 dark:text-amber-300 dark:hover:bg-amber-500/25"
                >
                  <MonitorSmartphone className="h-3.5 w-3.5" /> Virtual ATM
                </NavLink>
                <NavLink
                  to="/notifications"
                  className="relative rounded-xl border border-slate-200 p-2 text-slate-600 hover:bg-slate-50 dark:border-slate-700 dark:text-slate-300 dark:hover:bg-slate-800"
                >
                  <Bell className="h-4 w-4" />
                  {unreadCount > 0 && (
                    <span className="absolute -right-1 -top-1 flex h-4 w-4 items-center justify-center rounded-full bg-rose-600 text-[10px] font-bold text-white">
                      {unreadCount}
                    </span>
                  )}
                </NavLink>
              </>
            )}
          </div>
        </header>

        <main className="flex-1 p-4 sm:p-8 max-w-7xl w-full mx-auto">
          {children}
        </main>
      </div>
    </div>
  );
}
