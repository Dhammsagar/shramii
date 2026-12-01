import type { AuthResponse } from '../types';

/**
 * The session (JWT + user) is kept in sessionStorage:
 * - survives a page refresh, but is cleared when the tab is closed;
 * - like any JS-readable storage it can be stolen by XSS, so we never render raw HTML
 *   and the token expires after 1 hour. An httpOnly cookie would be safer but needs
 *   CSRF protection and makes the WebSocket handshake harder (see CONCEPTS.md).
 */
const KEY = 'shramii_session';

export function saveSession(session: AuthResponse): void {
  sessionStorage.setItem(KEY, JSON.stringify(session));
}

export function clearSession(): void {
  sessionStorage.removeItem(KEY);
}

export function msUntilExpiry(token: string): number {
  try {
    const payload = JSON.parse(atob(token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/'))) as { exp?: number };
    return payload.exp ? payload.exp * 1000 - Date.now() : 0;
  } catch {
    return 0;
  }
}

export function loadSession(): AuthResponse | null {
  const raw = sessionStorage.getItem(KEY);
  if (!raw) return null;
  try {
    const session = JSON.parse(raw) as AuthResponse;
    if (msUntilExpiry(session.token) <= 0) {
      clearSession();
      return null;
    }
    return session;
  } catch {
    clearSession();
    return null;
  }
}

export function getToken(): string | null {
  return loadSession()?.token ?? null;
}
