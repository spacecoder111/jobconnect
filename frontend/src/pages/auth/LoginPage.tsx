import React, { useEffect, useState } from 'react';
import { Link, useLocation, useNavigate, useSearchParams } from 'react-router-dom';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { Loader2, Mail, Lock, ArrowRight } from 'lucide-react';
import { authApi } from '../../api/services';
import { OAUTH_BASE } from '../../api/client';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { extractErrorMessage } from '../../utils/format';

const schema = z.object({
  email: z.string().email('Enter a valid email address'),
  password: z.string().min(1, 'Password is required'),
});
type FormData = z.infer<typeof schema>;

export const LoginPage: React.FC = () => {
  const { setSession } = useAuth();
  const { success, error, info } = useToast();
  const navigate = useNavigate();
  const location = useLocation();
  const [searchParams] = useSearchParams();
  const [googleEnabled, setGoogleEnabled] = useState(false);

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<FormData>({ resolver: zodResolver(schema) });

  useEffect(() => {
    const errParam = searchParams.get('error');
    if (errParam) error('Google sign-in failed. Please try email login or retry.');
    authApi.oauthStatus().then((r) => setGoogleEnabled(r.data.data.googleEnabled)).catch(() => {});
  }, [searchParams, error]);

  const onSubmit = async (values: FormData) => {
    try {
      const resp = await authApi.login(values.email, values.password);
      setSession(resp.data.data);
      success(`Welcome back, ${resp.data.data.user.fullName.split(' ')[0]}!`);
      const role = resp.data.data.user.role;
      const from = (location.state as { from?: string })?.from;
      if (from && from !== '/login') navigate(from, { replace: true });
      else if (role === 'RECRUITER') navigate('/recruiter', { replace: true });
      else if (role === 'ADMIN') navigate('/admin', { replace: true });
      else navigate('/jobs', { replace: true });
    } catch (err: unknown) {
      const code = (err as { response?: { data?: { code?: string } } })?.response?.data?.code;
      if (code === 'EMAIL_NOT_VERIFIED') {
        info('Please verify your email OTP. A fresh code has been sent.');
        navigate(`/verify-otp?email=${encodeURIComponent(values.email)}`);
        return;
      }
      error(extractErrorMessage(err, 'Invalid email or password'));
    }
  };

  return (
    <div className="mx-auto max-w-md py-6 sm:py-10">
      <div className="card p-6 sm:p-8">
        <div className="mb-6 text-center">
          <h1 className="text-2xl font-extrabold tracking-tight text-slate-900">Welcome back</h1>
          <p className="mt-1 text-sm text-slate-500">Sign in to your JobConnect account</p>
        </div>

        {googleEnabled && (
          <>
            <a
              href={`${OAUTH_BASE}/oauth2/authorization/google`}
              className="btn-secondary mb-4 w-full"
            >
              <svg className="h-4 w-4" viewBox="0 0 24 24">
                <path fill="#EA4335" d="M12 5.38c1.62 0 3.06.56 4.21 1.64l3.15-3.15C17.45 2.09 14.97 1 12 1 7.7 1 3.99 3.47 2.18 7.07l3.66 2.84c.87-2.6 3.3-4.53 6.16-4.53z" />
                <path fill="#4285F4" d="M22.56 12.25c0-.78-.07-1.53-.2-2.25H12v4.26h5.92c-.26 1.37-1.04 2.53-2.21 3.31v2.77h3.57c2.08-1.92 3.28-4.74 3.28-8.09z" />
                <path fill="#FBBC05" d="M5.84 14.09c-.22-.66-.35-1.36-.35-2.09s.13-1.43.35-2.09V7.07H2.18C1.43 8.55 1 10.22 1 12s.43 3.45 1.18 4.93l2.85-2.22.81-.62z" />
                <path fill="#34A853" d="M12 23c2.97 0 5.46-.98 7.28-2.66l-3.57-2.77c-.98.66-2.23 1.06-3.71 1.06-2.86 0-5.29-1.93-6.16-4.53H2.18v2.84C3.99 20.53 7.7 23 12 23z" />
              </svg>
              Continue with Google
            </a>
            <div className="relative my-4">
              <div className="absolute inset-0 flex items-center"><div className="w-full border-t border-slate-200" /></div>
              <div className="relative flex justify-center text-xs"><span className="bg-white px-2 text-slate-400">or sign in with email</span></div>
            </div>
          </>
        )}

        <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
          <div>
            <label className="label">Email</label>
            <div className="relative">
              <Mail className="absolute left-3.5 top-3 h-4 w-4 text-slate-400" />
              <input {...register('email')} type="email" placeholder="you@example.com" className="input pl-10" />
            </div>
            {errors.email && <p className="mt-1 text-xs text-rose-600">{errors.email.message}</p>}
          </div>

          <div>
            <div className="flex items-center justify-between">
              <label className="label">Password</label>
              <Link to="/forgot-password" className="mb-1.5 text-xs font-semibold text-brand-600 hover:underline">
                Forgot password?
              </Link>
            </div>
            <div className="relative">
              <Lock className="absolute left-3.5 top-3 h-4 w-4 text-slate-400" />
              <input {...register('password')} type="password" placeholder="Enter your password" className="input pl-10" />
            </div>
            {errors.password && <p className="mt-1 text-xs text-rose-600">{errors.password.message}</p>}
          </div>

          <button type="submit" disabled={isSubmitting} className="btn-primary w-full">
            {isSubmitting ? <Loader2 className="h-4 w-4 animate-spin" /> : null}
            {isSubmitting ? 'Signing in…' : 'Sign in'}
            {!isSubmitting && <ArrowRight className="h-4 w-4" />}
          </button>
        </form>

        <p className="mt-6 text-center text-sm text-slate-500">
          New to JobConnect?{' '}
          <Link to="/signup" className="font-semibold text-brand-600 hover:underline">
            Create an account
          </Link>
        </p>

        <div className="mt-5 rounded-xl bg-slate-50 p-3 text-[11px] leading-relaxed text-slate-500 border border-slate-100">
          <strong className="text-slate-700">Seeded test accounts:</strong><br />
          Candidate: <code>candidate@example.com</code> / <code>Candidate@123</code><br />
          Recruiter: <code>recruiter@nexustech.in</code> / <code>Recruiter@123</code>
        </div>
      </div>
    </div>
  );
};
