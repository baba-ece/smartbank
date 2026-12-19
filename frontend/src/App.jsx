import React from 'react';
import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import { AuthProvider } from './context/AuthContext';
import { ThemeProvider } from './context/ThemeContext';
import ProtectedRoute from './components/ProtectedRoute';

import LandingPage from './pages/LandingPage';
import RegisterPage from './pages/RegisterPage';
import LoginPage from './pages/LoginPage';
import CustomerDashboardPage from './pages/CustomerDashboardPage';
import BalanceEnquiryPage from './pages/BalanceEnquiryPage';
import DepositPage from './pages/DepositPage';
import WithdrawPage from './pages/WithdrawPage';
import TransferPage from './pages/TransferPage';
import BeneficiariesPage from './pages/BeneficiariesPage';
import MiniStatementPage from './pages/MiniStatementPage';
import TransactionHistoryPage from './pages/TransactionHistoryPage';
import PinManagementPage from './pages/PinManagementPage';
import ProfilePage from './pages/ProfilePage';
import NotificationsPage from './pages/NotificationsPage';
import AdminDashboardPage from './pages/AdminDashboardPage';
import AdminCustomersPage from './pages/AdminCustomersPage';
import AdminTransactionsPage from './pages/AdminTransactionsPage';
import AtmSimulationPage from './pages/AtmSimulationPage';

export default function App() {
  return (
    <ThemeProvider>
      <AuthProvider>
        <BrowserRouter>
          <Routes>
            <Route path="/" element={<LandingPage />} />
            <Route path="/register" element={<RegisterPage />} />
            <Route path="/login" element={<LoginPage />} />
            <Route path="/admin/login" element={<LoginPage adminMode />} />
            <Route path="/atm" element={<AtmSimulationPage />} />

            {/* Customer Routes */}
            <Route path="/dashboard" element={<ProtectedRoute role="CUSTOMER"><CustomerDashboardPage /></ProtectedRoute>} />
            <Route path="/balance" element={<ProtectedRoute role="CUSTOMER"><BalanceEnquiryPage /></ProtectedRoute>} />
            <Route path="/deposit" element={<ProtectedRoute role="CUSTOMER"><DepositPage /></ProtectedRoute>} />
            <Route path="/withdraw" element={<ProtectedRoute role="CUSTOMER"><WithdrawPage /></ProtectedRoute>} />
            <Route path="/transfer" element={<ProtectedRoute role="CUSTOMER"><TransferPage /></ProtectedRoute>} />
            <Route path="/beneficiaries" element={<ProtectedRoute role="CUSTOMER"><BeneficiariesPage /></ProtectedRoute>} />
            <Route path="/mini-statement" element={<ProtectedRoute role="CUSTOMER"><MiniStatementPage /></ProtectedRoute>} />
            <Route path="/transactions" element={<ProtectedRoute role="CUSTOMER"><TransactionHistoryPage /></ProtectedRoute>} />
            <Route path="/pin" element={<ProtectedRoute role="CUSTOMER"><PinManagementPage /></ProtectedRoute>} />
            <Route path="/profile" element={<ProtectedRoute role="CUSTOMER"><ProfilePage /></ProtectedRoute>} />
            <Route path="/notifications" element={<ProtectedRoute role="CUSTOMER"><NotificationsPage /></ProtectedRoute>} />

            {/* Admin Routes */}
            <Route path="/admin" element={<ProtectedRoute role="ADMIN"><AdminDashboardPage /></ProtectedRoute>} />
            <Route path="/admin/customers" element={<ProtectedRoute role="ADMIN"><AdminCustomersPage /></ProtectedRoute>} />
            <Route path="/admin/transactions" element={<ProtectedRoute role="ADMIN"><AdminTransactionsPage /></ProtectedRoute>} />

            <Route path="*" element={<Navigate to="/" replace />} />
          </Routes>
        </BrowserRouter>
      </AuthProvider>
    </ThemeProvider>
  );
}
