import React, { useEffect, useRef } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { Loader2 } from 'lucide-react';
import { authApi } from '../../api/services';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';

export const OAuthCallbackPage: React.FC = () => {
  const { setSession } = useAuth();
  const { success, error } = useToast();
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const executed = useRef(false);

  useEffect(() => {
    // Guard against React StrictMode double-invoking single-use code exchange
    if (executed.current) return;
    executed.current = true;

    const code = searchParams.get('code');

    (async () => {
      try {
        const resp = code
          ? await authApi.exchangeOAuthCode(code)
          : await authApi.refresh();
        setSession(resp.data.data);
        success('Signed in with Google!');
        const role = resp.data.data.user.role;
        navigate(role === 'RECRUITER' ? '/recruiter' : role === 'ADMIN' ? '/admin' : '/jobs', { replace: true });
      } catch {
        error('Google authentication session could not be established. Please try again.');
        navigate('/login', { replace: true });
      }
    })();
  }, [setSession, success, error, navigate, searchParams]);

  return (
    <div className="flex min-h-[55vh] flex-col items-center justify-center gap-3">
      <Loader2 className="h-8 w-8 animate-spin text-brand-600" />
      <p className="text-sm font-medium text-slate-600">Completing Google sign-in…</p>
    </div>
  );
};
