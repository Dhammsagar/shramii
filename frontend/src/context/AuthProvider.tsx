import { useCallback, useEffect, useMemo, useState, type ReactNode } from 'react';
import { loginRequest, signupRequest } from '../api/auth';
import { setUnauthorizedHandler } from '../api/client';
import { clearSession, loadSession, msUntilExpiry, saveSession } from '../api/tokenStorage';
import type { AuthResponse } from '../types';
import { AuthContext, type AuthContextValue } from './AuthContext';

export function AuthProvider({ children }: { children: ReactNode }) {
  const [session, setSession] = useState<AuthResponse | null>(loadSession);

  const logout = useCallback(() => {
    clearSession();
    setSession(null);
  }, []);

  const startSession = useCallback((response: AuthResponse) => {
    saveSession(response);
    setSession(response);
    return response.user;
  }, []);

  const login = useCallback(
    async (email: string, password: string) => startSession(await loginRequest(email, password)),
    [startSession],
  );

  const signup = useCallback(
    async (name: string, email: string, password: string) => startSession(await signupRequest(name, email, password)),
    [startSession],
  );

  // Any 401 from the API logs the user out
  useEffect(() => {
    setUnauthorizedHandler(logout);
    return () => setUnauthorizedHandler(null);
  }, [logout]);

  // Log out automatically when the JWT expires (timer cleared on unmount / new session)
  useEffect(() => {
    if (!session) return;
    const timer = window.setTimeout(logout, Math.max(msUntilExpiry(session.token), 0));
    return () => window.clearTimeout(timer);
  }, [session, logout]);

  const value = useMemo<AuthContextValue>(
    () => ({ user: session?.user ?? null, token: session?.token ?? null, login, signup, logout }),
    [session, login, signup, logout],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}
