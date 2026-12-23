import axios, { AxiosError, InternalAxiosRequestConfig } from 'axios';

const RAW_ENV_BASE = (import.meta.env.VITE_API_BASE_URL || '').replace(/\/+$/, '');

// Direct backend origin for Google OAuth2 redirect (matches Google Cloud redirect URI)
export const OAUTH_BASE = RAW_ENV_BASE;

// On Vercel, proxy /api/* same-origin via vercel.json rewrites so HttpOnly refresh cookies
// are 100% first-party (fixes iPhone Safari, Chrome Incognito, Brave & Firefox cookie blocking).
const isVercelHost = typeof window !== 'undefined' && window.location.hostname.endsWith('.vercel.app');
export const API_BASE = isVercelHost ? '' : RAW_ENV_BASE;

// Keep short-lived access token in memory only (never localStorage) for stronger XSS resilience
let accessTokenMemory: string | null = null;
let onAuthCleared: (() => void) | null = null;

export function setAccessToken(token: string | null) {
  accessTokenMemory = token;
}

export function getAccessToken(): string | null {
  return accessTokenMemory;
}

export function registerAuthClearHandler(handler: () => void) {
  onAuthCleared = handler;
}

export const api = axios.create({
  baseURL: API_BASE,
  withCredentials: true,
  headers: {
    'Content-Type': 'application/json',
  },
});

api.interceptors.request.use((config: InternalAxiosRequestConfig) => {
  if (accessTokenMemory && !config.headers.Authorization) {
    config.headers.Authorization = `Bearer ${accessTokenMemory}`;
  }
  return config;
});

type QueueEntry = {
  resolve: (token: string) => void;
  reject: (err: unknown) => void;
};

let isRefreshing = false;
let failedQueue: QueueEntry[] = [];

function processQueue(error: unknown, token: string | null) {
  failedQueue.forEach((p) => {
    if (error || !token) p.reject(error);
    else p.resolve(token);
  });
  failedQueue = [];
}

api.interceptors.response.use(
  (res) => res,
  async (error: AxiosError) => {
    const original = error.config as (InternalAxiosRequestConfig & { _retry?: boolean }) | undefined;
    if (!original || !error.response) return Promise.reject(error);

    const url = original.url || '';
    const isAuthRoute =
      url.includes('/api/auth/login') ||
      url.includes('/api/auth/register') ||
      url.includes('/api/auth/refresh') ||
      url.includes('/api/auth/verify-email') ||
      url.includes('/api/auth/forgot-password') ||
      url.includes('/api/auth/reset-password');

    if (error.response.status === 401 && !original._retry && !isAuthRoute) {
      if (isRefreshing) {
        return new Promise<string>((resolve, reject) => {
          failedQueue.push({ resolve, reject });
        }).then((newToken) => {
          original.headers.Authorization = `Bearer ${newToken}`;
          return api(original);
        });
      }

      original._retry = true;
      isRefreshing = true;

      try {
        const resp = await axios.post(`${API_BASE}/api/auth/refresh`, {}, { withCredentials: true });
        const newToken: string = resp.data.data.accessToken;
        setAccessToken(newToken);
        processQueue(null, newToken);
        original.headers.Authorization = `Bearer ${newToken}`;
        return api(original);
      } catch (refreshErr) {
        setAccessToken(null);
        processQueue(refreshErr, null);
        if (onAuthCleared) onAuthCleared();
        return Promise.reject(refreshErr);
      } finally {
        isRefreshing = false;
      }
    }

    return Promise.reject(error);
  }
);
