import React, { useEffect, useState } from 'react';
import { CheckCircle2, Crown, Download, Receipt, ShieldCheck } from 'lucide-react';
import { paymentApi } from '../../api/services';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { RazorpayCheckoutButton } from '../../components/RazorpayCheckoutButton';
import { extractErrorMessage, formatDate, triggerBlobDownload } from '../../utils/format';
import type { Payment, PlanInfo } from '../../types';

export const BillingPage: React.FC = () => {
  const { user } = useAuth();
  const { error, success } = useToast();
  const [plans, setPlans] = useState<PlanInfo[]>([]);
  const [history, setHistory] = useState<Payment[]>([]);

  const loadData = () => {
    paymentApi.plans().then((r) => setPlans(r.data.data)).catch(() => {});
    if (user) {
      paymentApi.history().then((r) => setHistory(r.data.data)).catch(() => {});
    }
  };

  useEffect(() => {
    loadData();
  }, [user?.id]); // eslint-disable-line react-hooks/exhaustive-deps

  const downloadInvoice = async (p: Payment) => {
    try {
      const resp = await paymentApi.downloadInvoice(p.id);
      triggerBlobDownload(resp.data, `${p.receiptNumber}.pdf`);
      success('Invoice PDF downloaded');
    } catch (e) {
      error(extractErrorMessage(e));
    }
  };

  return (
    <div className="space-y-8">
      <div className="text-center">
        <div className="mb-2 inline-flex items-center gap-1.5 rounded-full border border-amber-200 bg-amber-50 px-3 py-1 text-xs font-bold text-amber-700">
          <Crown className="h-3.5 w-3.5" /> Simple Transparent Pricing (INR)
        </div>
        <h1 className="text-3xl font-extrabold tracking-tight text-slate-900">Accelerate your job search</h1>
        <p className="mx-auto mt-2 max-w-xl text-sm text-slate-500">
          Secure instant payments via Razorpay — UPI QR, Debit/Credit Cards, and NetBanking with cryptographic HMAC verification.
        </p>
      </div>

      {user && (
        <div className="card flex flex-wrap items-center justify-between gap-4 border-brand-200 bg-brand-50/40 p-5">
          <div>
            <p className="text-xs font-bold uppercase tracking-wide text-brand-700">Current Plan</p>
            <p className="text-lg font-extrabold text-slate-900">
              {user.effectivePlan === 'FREE' ? 'Free Starter' : user.effectivePlan === 'PRO_PASS_90D' ? 'Pro Pass (90 Days)' : 'Pro Monthly'}
            </p>
            {user.isPro && user.planExpiresAt && (
              <p className="text-xs text-slate-600">Active until {formatDate(user.planExpiresAt)}</p>
            )}
          </div>
          <div className="text-right">
            <p className="text-xs font-semibold text-slate-500">Monthly ATS Scans</p>
            <p className="text-lg font-extrabold tabular-nums text-slate-900">
              {user.isPro ? 'Unlimited' : `${user.monthlyAtsScansUsed} / ${user.monthlyAtsScansLimit}`}
            </p>
          </div>
        </div>
      )}

      {/* Plans Grid */}
      <div className="grid gap-5 lg:grid-cols-3">
        {plans.map((plan) => {
          const isCurrent = user?.effectivePlan === plan.code;
          return (
            <div
              key={plan.code}
              className={`card relative flex flex-col justify-between p-6 ${
                plan.popular ? 'border-2 border-brand-600 shadow-lg ring-4 ring-brand-500/10' : ''
              }`}
            >
              {plan.popular && (
                <span className="absolute -top-3 right-5 rounded-full bg-brand-600 px-3 py-0.5 text-[11px] font-bold text-white">
                  MOST POPULAR
                </span>
              )}
              <div>
                <h2 className="text-lg font-extrabold text-slate-900">{plan.name}</h2>
                <div className="mt-3 flex items-baseline gap-1.5">
                  <span className="text-4xl font-extrabold tracking-tight text-slate-900">₹{plan.priceInr}</span>
                  <span className="text-xs font-medium text-slate-500">{plan.billingLabel}</span>
                </div>
                <ul className="mt-5 space-y-2.5">
                  {plan.features.map((f) => (
                    <li key={f} className="flex items-start gap-2 text-sm text-slate-600">
                      <CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0 text-emerald-500" />
                      <span>{f}</span>
                    </li>
                  ))}
                </ul>
              </div>
              <div className="mt-6">
                {plan.code === 'FREE' ? (
                  <button disabled className="btn-secondary w-full opacity-70">
                    {isCurrent ? 'Current Plan' : 'Included Free'}
                  </button>
                ) : (
                  <RazorpayCheckoutButton
                    planCode={plan.code}
                    label={isCurrent ? 'Extend Plan' : `Upgrade to ${plan.name}`}
                    className={plan.popular ? 'btn-primary w-full !py-3' : 'btn-secondary w-full !py-3'}
                    onSuccess={loadData}
                  />
                )}
              </div>
            </div>
          );
        })}
      </div>

      <p className="flex items-center justify-center gap-1.5 text-xs text-slate-500">
        <ShieldCheck className="h-4 w-4 text-emerald-600" /> 256-bit TLS + Razorpay HMAC-SHA256 verified checkout • Automatic GST-ready PDF invoices
      </p>

      {/* Payment History */}
      {user && (
        <div className="card overflow-hidden">
          <div className="flex items-center gap-2 border-b border-slate-100 px-5 py-4">
            <Receipt className="h-4 w-4 text-slate-500" />
            <h3 className="text-sm font-bold text-slate-900">Billing &amp; Invoice History</h3>
          </div>
          {history.length === 0 ? (
            <p className="px-5 py-10 text-center text-sm text-slate-400">No transactions yet.</p>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full text-left text-sm">
                <thead className="bg-slate-50 text-xs uppercase text-slate-500">
                  <tr>
                    <th className="px-5 py-3">Receipt #</th>
                    <th className="px-5 py-3">Plan</th>
                    <th className="px-5 py-3">Amount</th>
                    <th className="px-5 py-3">Status</th>
                    <th className="px-5 py-3">Date</th>
                    <th className="px-5 py-3 text-right">Invoice</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {history.map((p) => (
                    <tr key={p.id}>
                      <td className="px-5 py-3 font-mono text-xs font-semibold text-slate-700">{p.receiptNumber}</td>
                      <td className="px-5 py-3 font-medium text-slate-800">{p.planCode}</td>
                      <td className="px-5 py-3 font-bold tabular-nums">₹{p.amountInr}</td>
                      <td className="px-5 py-3">
                        <span className={`rounded-full px-2 py-0.5 text-[11px] font-bold ${
                          p.status === 'CAPTURED' ? 'bg-emerald-50 text-emerald-700' : p.status === 'FAILED' ? 'bg-rose-50 text-rose-700' : 'bg-amber-50 text-amber-700'
                        }`}>
                          {p.status}
                        </span>
                      </td>
                      <td className="px-5 py-3 text-xs text-slate-500">{formatDate(p.paidAt || p.createdAt)}</td>
                      <td className="px-5 py-3 text-right">
                        <button onClick={() => downloadInvoice(p)} className="inline-flex items-center gap-1 text-xs font-semibold text-brand-600 hover:underline">
                          <Download className="h-3.5 w-3.5" /> PDF
                        </button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>
      )}
    </div>
  );
};
