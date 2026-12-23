import React, { createContext, useCallback, useContext, useEffect, useRef, useState } from 'react';
import { authApi, userApi } from '../api/services';
import { registerAuthClearHandler, setAccessToken } from '../api/client';
import type { AuthResponse, User } from '../types';

interface AuthContextValue {
  user: User | null;
  loading: boolean;
  setSession: (auth: AuthResponse) => void;
  refreshUser: () => Promise<User | null>;
  logout: () => Promise<void>;
}

const AuthContext = createContext<AuthContextValue | null>(null);

export const AuthProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [user, setUser] = useState<User | null>(null);
  const [loading, setLoading] = useState(true);
  const sessionEpoch = useRef(0);
  const bootStarted = useRef(false);

  const setSession = useCallback((auth: AuthResponse) => {
    sessionEpoch.current += 1;
    setAccessToken(auth.accessToken);
    setUser(auth.user);
  }, []);

  const refreshUser = useCallback(async (): Promise<User | null> => {
    try {
      const resp = await userApi.me();
      setUser(resp.data.data);
      return resp.data.data;
    } catch {
      return null;
    }
  }, []);

  const logout = useCallback(async () => {
    sessionEpoch.current += 1;
    try {
      await authApi.logout();
    } catch {
      // ignore network error on logout
    } finally {
      setAccessToken(null);
      setUser(null);
    }
  }, []);

  useEffect(() => {
    registerAuthClearHandler(() => {
      sessionEpoch.current += 1;
      setUser(null);
    });

    // Guard against React StrictMode double-firing refresh token rotation
    if (bootStarted.current) return;
    bootStarted.current = true;

    // Skip boot refresh on OAuth callback route so it never races with single-use code exchange
    if (window.location.pathname === '/oauth/callback') {
      setLoading(false);
      return;
    }

    const startEpoch = sessionEpoch.current;
    (async () => {
      try {
        const resp = await authApi.refresh();
        if (sessionEpoch.current === startEpoch) {
          setAccessToken(resp.data.data.accessToken);
          setUser(resp.data.data.user);
        }
      } catch {
        if (sessionEpoch.current === startEpoch) {
          setAccessToken(null);
          setUser(null);
        }
      } finally {
        setLoading(false);
      }
    })();
  }, []);

  return (
    <AuthContext.Provider value={{ user, loading, setSession, refreshUser, logout }}>
      {children}
    </AuthContext.Provider>
  );
};

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used within AuthProvider');
  return ctx;
}
