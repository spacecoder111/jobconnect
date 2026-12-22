import React, { createContext, useCallback, useContext, useEffect, useState } from 'react';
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

  const setSession = useCallback((auth: AuthResponse) => {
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
      setUser(null);
    });

    // Silently restore session from HttpOnly refresh cookie on app boot
    let mounted = true;
    (async () => {
      try {
        const resp = await authApi.refresh();
        if (mounted) {
          setAccessToken(resp.data.data.accessToken);
          setUser(resp.data.data.user);
        }
      } catch {
        if (mounted) {
          setAccessToken(null);
          setUser(null);
        }
      } finally {
        if (mounted) setLoading(false);
      }
    })();

    return () => {
      mounted = false;
    };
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
