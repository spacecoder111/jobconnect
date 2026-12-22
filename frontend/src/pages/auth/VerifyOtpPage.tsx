import React, { useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { Loader2, MailCheck, RotateCcw } from 'lucide-react';
import { authApi } from '../../api/services';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { extractErrorMessage } from '../../utils/format';

export const VerifyOtpPage: React.FC = () => {
  const [searchParams] = useSearchParams();
  const [email, setEmail] = useState(searchParams.get('email') || '');
  const [otp, setOtp] = useState('');
  const [loading, setLoading] = useState(false);
  const [resending, setResending] = useState(false);
  const { setSession } = useAuth();
  const { success, error } = useToast();
  const navigate = useNavigate();

  const handleVerify = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!email || !/^\d{6}$/.test(otp.trim())) {
      error('Please enter your email and a valid 6-digit OTP code');
      return;
    }
    setLoading(true);
    try {
      const resp = await authApi.verifyEmail(email.trim(), otp.trim());
      setSession(resp.data.data);
      success('Email verified! Welcome to JobConnect.');
      const role = resp.data.data.user.role;
      navigate(role === 'RECRUITER' ? '/recruiter' : '/jobs', { replace: true });
    } catch (err) {
      error(extractErrorMessage(err, 'Invalid or expired OTP'));
    } finally {
      setLoading(false);
    }
  };

  const handleResend = async () => {
    if (!email) {
      error('Enter your email address first');
      return;
    }
    setResending(true);
    try {
      await authApi.resendOtp(email.trim());
      success('A new 6-digit OTP has been sent to your email.');
    } catch (err) {
      error(extractErrorMessage(err));
    } finally {
      setResending(false);
    }
  };

  return (
    <div className="mx-auto max-w-md py-8 sm:py-12">
      <div className="card p-6 sm:p-8 text-center">
        <div className="mx-auto mb-4 flex h-12 w-12 items-center justify-center rounded-2xl bg-brand-50 text-brand-600">
          <MailCheck className="h-6 w-6" />
        </div>
        <h1 className="text-2xl font-extrabold text-slate-900">Verify your email</h1>
        <p className="mt-1.5 text-sm text-slate-500">
          Enter the 6-digit code sent to your inbox. (In local dev without SMTP, check backend console logs.)
        </p>

        <form onSubmit={handleVerify} className="mt-6 space-y-4 text-left">
          <div>
            <label className="label">Email</label>
            <input value={email} onChange={(e) => setEmail(e.target.value)} type="email" className="input" required />
          </div>
          <div>
            <label className="label">6-Digit OTP Code</label>
            <input
              value={otp}
              onChange={(e) => setOtp(e.target.value.replace(/\D/g, '').slice(0, 6))}
              inputMode="numeric"
              placeholder="123456"
              className="input text-center font-mono text-2xl font-bold tracking-[0.4em]"
              required
            />
          </div>
          <button type="submit" disabled={loading} className="btn-primary w-full">
            {loading && <Loader2 className="h-4 w-4 animate-spin" />}
            {loading ? 'Verifying…' : 'Verify & Continue'}
          </button>
        </form>

        <button
          onClick={handleResend}
          disabled={resending}
          className="mt-4 inline-flex items-center gap-1.5 text-sm font-semibold text-brand-600 hover:underline disabled:opacity-60"
        >
          <RotateCcw className="h-3.5 w-3.5" />
          {resending ? 'Sending…' : 'Resend OTP Code'}
        </button>
      </div>
    </div>
  );
};
