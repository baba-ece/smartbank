import React from 'react';
import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { describe, it, expect, vi } from 'vitest';
import LandingPage from '../pages/LandingPage';
import AtmSimulationPage from '../pages/AtmSimulationPage';
import LoginPage from '../pages/LoginPage';
import { AuthProvider } from '../context/AuthContext';
import { ThemeProvider } from '../context/ThemeContext';

vi.mock('../api/client', () => ({
  default: {
    get: vi.fn(() => Promise.resolve({ data: { data: [] } })),
    post: vi.fn(() => Promise.resolve({ data: { data: {} } })),
    interceptors: { request: { use: vi.fn() }, response: { use: vi.fn() } }
  },
  extractError: (e, fb) => fb,
  generateIdempotencyKey: () => 'test-key-1'
}));

describe('SmartBank Frontend Components', () => {
  it('renders SmartBank Landing Page with navigation actions', async () => {
    render(
      <MemoryRouter>
        <LandingPage />
      </MemoryRouter>
    );
    expect(await screen.findByText(/Banking Reimagined with/i)).toBeInTheDocument();
    expect(screen.getByText(/Launch Virtual ATM/i)).toBeInTheDocument();
    await waitFor(() => expect(screen.getByText(/Launch Virtual ATM/i)).toBeInTheDocument());
  });

  it('renders Login Page with demo credential helper and forgot password toggle', () => {
    render(
      <AuthProvider>
        <MemoryRouter>
          <LoginPage />
        </MemoryRouter>
      </AuthProvider>
    );
    expect(screen.getByText(/Sign In to SmartBank/i)).toBeInTheDocument();
    fireEvent.click(screen.getByText(/Forgot Password\?/i));
    expect(screen.getByText(/Forgot Password Recovery/i)).toBeInTheDocument();
  });

  it('renders Virtual ATM Simulation welcome screen and transitions to PIN keypad', () => {
    render(
      <MemoryRouter>
        <AtmSimulationPage />
      </MemoryRouter>
    );
    expect(screen.getByText(/Welcome to SmartBank ATM/i)).toBeInTheDocument();
    fireEvent.click(screen.getByText(/Demo Card 1/i));
    fireEvent.click(screen.getByText(/Insert Card & Proceed/i));
    expect(screen.getByText(/Enter Your 4-Digit ATM PIN/i)).toBeInTheDocument();
  });

  it('toggles between light and dark mode using ThemeToggle', async () => {
    document.documentElement.classList.remove('dark');
    render(
      <ThemeProvider>
        <MemoryRouter>
          <LandingPage />
        </MemoryRouter>
      </ThemeProvider>
    );

    const toggleToDark = await screen.findByRole('button', { name: /switch to dark mode/i });
    fireEvent.click(toggleToDark);
    expect(document.documentElement.classList.contains('dark')).toBe(true);
    expect(screen.getByRole('button', { name: /switch to light mode/i })).toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: /switch to light mode/i }));
    expect(document.documentElement.classList.contains('dark')).toBe(false);
    expect(screen.getByRole('button', { name: /switch to dark mode/i })).toBeInTheDocument();
  });
});
