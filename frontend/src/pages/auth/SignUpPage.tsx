import React from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { Loader2, User, Building2 } from 'lucide-react';
import { authApi } from '../../api/services';
import { useToast } from '../../context/ToastContext';
import { extractErrorMessage } from '../../utils/format';

const schema = z.object({
  role: z.enum(['CANDIDATE', 'RECRUITER']),
  fullName: z.string().min(2, 'Full name is required'),
  email: z.string().email('Enter a valid email address'),
  phone: z.string().optional(),
  companyName: z.string().optional(),
  password: z
    .string()
    .min(8, 'Must be at least 8 characters')
    .regex(/^(?=.*[a-z])(?=.*[A-Z])(?=.*\d)(?=.*[^A-Za-z\d]).+$/, 'Include upper, lower, digit, and special character'),
});
type FormData = z.infer<typeof schema>;

export const SignUpPage: React.FC = () => {
  const { success, error } = useToast();
  const navigate = useNavigate();

  const {
    register,
    watch,
    setValue,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<FormData>({
    resolver: zodResolver(schema),
    defaultValues: { role: 'CANDIDATE' },
  });

  const role = watch('role');

  const onSubmit = async (values: FormData) => {
    try {
      await authApi.register(values);
      success('Account created! Enter the 6-digit OTP sent to your email.');
      navigate(`/verify-otp?email=${encodeURIComponent(values.email)}`);
    } catch (err) {
      error(extractErrorMessage(err, 'Could not create account'));
    }
  };

  return (
    <div className="mx-auto max-w-md py-6 sm:py-10">
      <div className="card p-6 sm:p-8">
        <div className="mb-6 text-center">
          <h1 className="text-2xl font-extrabold tracking-tight text-slate-900">Create your account</h1>
          <p className="mt-1 text-sm text-slate-500">Email OTP verification protects every account</p>
        </div>

        <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
          <div className="grid grid-cols-2 gap-2.5">
            {[
              { value: 'CANDIDATE' as const, label: 'Job Seeker', icon: User },
              { value: 'RECRUITER' as const, label: 'Recruiter', icon: Building2 },
            ].map(({ value, label, icon: Icon }) => (
              <button
                key={value}
                type="button"
                onClick={() => setValue('role', value)}
                className={`flex items-center justify-center gap-2 rounded-xl border-2 px-3 py-2.5 text-sm font-semibold transition ${
                  role === value
                    ? 'border-brand-600 bg-brand-50 text-brand-700'
                    : 'border-slate-200 bg-white text-slate-600 hover:bg-slate-50'
                }`}
              >
                <Icon className="h-4 w-4" />
                {label}
              </button>
            ))}
          </div>

          <div>
            <label className="label">Full Name</label>
            <input {...register('fullName')} placeholder="e.g. Aarav Mehta" className="input" />
            {errors.fullName && <p className="mt-1 text-xs text-rose-600">{errors.fullName.message}</p>}
          </div>

          {role === 'RECRUITER' && (
            <div>
              <label className="label">Company Name</label>
              <input {...register('companyName')} placeholder="e.g. NexusTech Labs" className="input" />
            </div>
          )}

          <div>
            <label className="label">Email Address</label>
            <input {...register('email')} type="email" placeholder="you@example.com" className="input" />
            {errors.email && <p className="mt-1 text-xs text-rose-600">{errors.email.message}</p>}
          </div>

          <div>
            <label className="label">Phone (optional)</label>
            <input {...register('phone')} placeholder="+91 9876543210" className="input" />
          </div>

          <div>
            <label className="label">Password</label>
            <input {...register('password')} type="password" placeholder="Min 8 chars, Aa1@" className="input" />
            {errors.password && <p className="mt-1 text-xs text-rose-600">{errors.password.message}</p>}
            <p className="mt-1 text-[11px] text-slate-400">Must include uppercase, lowercase, number, and symbol.</p>
          </div>

          <button type="submit" disabled={isSubmitting} className="btn-primary w-full">
            {isSubmitting && <Loader2 className="h-4 w-4 animate-spin" />}
            {isSubmitting ? 'Creating account…' : 'Sign Up & Send OTP'}
          </button>
        </form>

        <p className="mt-6 text-center text-sm text-slate-500">
          Already have an account?{' '}
          <Link to="/login" className="font-semibold text-brand-600 hover:underline">
            Sign in
          </Link>
        </p>
      </div>
    </div>
  );
};
