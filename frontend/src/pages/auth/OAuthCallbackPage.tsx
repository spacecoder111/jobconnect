import React, { useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { Loader2 } from 'lucide-react';
import { authApi } from '../../api/services';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';

export const OAuthCallbackPage: React.FC = () => {
  const { setSession } = useAuth();
  const { success, error } = useToast();
  const navigate = useNavigate();

  useEffect(() => {
    (async () => {
      try {
        const resp = await authApi.refresh();
        setSession(resp.data.data);
        success('Signed in with Google!');
        const role = resp.data.data.user.role;
        navigate(role === 'RECRUITER' ? '/recruiter' : role === 'ADMIN' ? '/admin' : '/jobs', { replace: true });
      } catch {
        error('Google authentication session could not be established.');
        navigate('/login', { replace: true });
      }
    })();
  }, [setSession, success, error, navigate]);

  return (
    <div className="flex min-h-[55vh] flex-col items-center justify-center gap-3">
      <Loader2 className="h-8 w-8 animate-spin text-brand-600" />
      <p className="text-sm font-medium text-slate-600">Completing Google sign-in…</p>
    </div>
  );
};
