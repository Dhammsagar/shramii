import { render } from '@testing-library/react';
import type { ReactElement } from 'react';
import { vi } from 'vitest';
import { AuthContext, type AuthContextValue } from '../context/AuthContext';
import type { User } from '../types';

/** Renders a component with a fake AuthContext, so tests do not call the real API. */
export function renderWithAuth(ui: ReactElement, overrides: Partial<AuthContextValue> = {}) {
  const value: AuthContextValue = {
    user: null,
    token: null,
    login: vi.fn<(email: string, password: string) => Promise<User>>(),
    signup: vi.fn<(name: string, email: string, password: string) => Promise<User>>(),
    logout: vi.fn<() => void>(),
    ...overrides,
  };
  render(<AuthContext.Provider value={value}>{ui}</AuthContext.Provider>);
  return value;
}
