import React, { useEffect, useState } from 'react';
import { ShieldCheck, Users, Briefcase, IndianRupee, CheckCircle2, XCircle, Building2, RefreshCw, Loader2 } from 'lucide-react';
import { adminApi } from '../../api/services';
import { useToast } from '../../context/ToastContext';
import { extractErrorMessage } from '../../utils/format';
import type { AdminStats, Company, Job, JobStatus } from '../../types';

export const AdminDashboardPage: React.FC = () => {
  const { success, error } = useToast();
  const [stats, setStats] = useState<AdminStats | null>(null);
  const [companies, setCompanies] = useState<Company[]>([]);
  const [jobs, setJobs] = useState<Job[]>([]);
  const [tab, setTab] = useState<'companies' | 'jobs'>('companies');
  const [syncing, setSyncing] = useState(false);

  const handleSyncJobs = async () => {
    setSyncing(true);
    try {
      const resp = await adminApi.syncJobs();
      success(resp.data.message);
      loadAll();
    } catch (e) {
      error(extractErrorMessage(e, 'Failed to sync external jobs'));
    } finally {
      setSyncing(false);
    }
  };

  const loadAll = () => {
    Promise.all([adminApi.stats(), adminApi.companies(), adminApi.jobs()])
      .then(([s, c, j]) => {
        setStats(s.data.data);
        setCompanies(c.data.data);
        setJobs(j.data.data);
      })
      .catch((e) => error(extractErrorMessage(e)));
  };

  useEffect(() => {
    loadAll();
  }, []); // eslint-disable-line react-hooks/exhaustive-deps

  const toggleVerify = async (c: Company) => {
    try {
      const resp = await adminApi.verifyCompany(c.id, !c.verified);
      setCompanies((prev) => prev.map((x) => (x.id === c.id ? resp.data.data : x)));
      success(!c.verified ? 'Company verified!' : 'Verification removed');
    } catch (e) {
      error(extractErrorMessage(e));
    }
  };

  const moderate = async (jobId: number, status: JobStatus) => {
    try {
      const resp = await adminApi.moderateJob(jobId, status);
      setJobs((prev) => prev.map((j) => (j.id === jobId ? resp.data.data : j)));
      success(`Job marked ${status}`);
    } catch (e) {
      error(extractErrorMessage(e));
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="flex items-center gap-2.5">
          <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-slate-900 text-white">
            <ShieldCheck className="h-5 w-5" />
          </div>
          <div>
            <h1 className="text-2xl font-extrabold tracking-tight text-slate-900">Admin Console</h1>
            <p className="text-sm text-slate-500">Verify recruiters, moderate jobs, sync live feeds, and monitor revenue.</p>
          </div>
        </div>
        <button onClick={handleSyncJobs} disabled={syncing} className="btn-primary">
          {syncing ? <Loader2 className="h-4 w-4 animate-spin" /> : <RefreshCw className="h-4 w-4" />}
          {syncing ? 'Syncing Live Jobs…' : 'Sync Live Jobs Now'}
        </button>
      </div>

      <div className="grid grid-cols-2 gap-4 lg:grid-cols-4">
        {[
          { label: 'Total Users', value: stats?.totalUsers ?? 0, icon: Users },
          { label: 'Pro Subscribers', value: stats?.proSubscribers ?? 0, icon: ShieldCheck },
          { label: 'Active Jobs', value: stats?.activeJobs ?? 0, icon: Briefcase },
          { label: 'Captured Revenue', value: `₹${((stats?.totalRevenuePaise ?? 0) / 100).toLocaleString('en-IN')}`, icon: IndianRupee },
        ].map(({ label, value, icon: Icon }) => (
          <div key={label} className="card p-5">
            <Icon className="mb-2 h-5 w-5 text-brand-600" />
            <p className="text-2xl font-extrabold tabular-nums text-slate-900">{value}</p>
            <p className="text-xs text-slate-500">{label}</p>
          </div>
        ))}
      </div>

      <div className="inline-flex rounded-xl border border-slate-200 bg-white p-1">
        <button onClick={() => setTab('companies')} className={`rounded-lg px-4 py-2 text-sm font-semibold ${tab === 'companies' ? 'bg-slate-900 text-white' : 'text-slate-600'}`}>
          Recruiters &amp; Companies ({companies.length})
        </button>
        <button onClick={() => setTab('jobs')} className={`rounded-lg px-4 py-2 text-sm font-semibold ${tab === 'jobs' ? 'bg-slate-900 text-white' : 'text-slate-600'}`}>
          Moderate Jobs ({jobs.length})
        </button>
      </div>

      {tab === 'companies' ? (
        <div className="card divide-y divide-slate-100">
          {companies.map((c) => (
            <div key={c.id} className="flex flex-wrap items-center justify-between gap-3 p-4 sm:p-5">
              <div>
                <div className="flex items-center gap-2">
                  <Building2 className="h-4 w-4 text-slate-400" />
                  <span className="font-bold text-slate-900">{c.name}</span>
                  {c.verified ? (
                    <span className="rounded-full bg-emerald-50 px-2 py-0.5 text-[10.5px] font-bold text-emerald-700">Verified</span>
                  ) : (
                    <span className="rounded-full bg-amber-50 px-2 py-0.5 text-[10.5px] font-bold text-amber-700">Pending</span>
                  )}
                </div>
                <p className="mt-0.5 text-xs text-slate-500">{c.recruiterName} ({c.recruiterEmail}) • {c.location || 'No location'}</p>
              </div>
              <button onClick={() => toggleVerify(c)} className={c.verified ? 'btn-secondary !py-1.5 !text-xs' : 'btn-primary !py-1.5 !text-xs'}>
                {c.verified ? <XCircle className="h-3.5 w-3.5" /> : <CheckCircle2 className="h-3.5 w-3.5" />}
                {c.verified ? 'Revoke' : 'Verify Employer'}
              </button>
            </div>
          ))}
        </div>
      ) : (
        <div className="card divide-y divide-slate-100">
          {jobs.map((j) => (
            <div key={j.id} className="flex flex-wrap items-center justify-between gap-3 p-4 sm:p-5">
              <div>
                <p className="font-bold text-slate-900">{j.title}</p>
                <p className="text-xs text-slate-500">{j.companyName} • {j.location} • Status: <strong>{j.status}</strong></p>
              </div>
              <div className="flex gap-2">
                {j.status !== 'ACTIVE' && (
                  <button onClick={() => moderate(j.id, 'ACTIVE')} className="btn-primary !py-1.5 !px-3 !text-xs">Approve</button>
                )}
                {j.status !== 'REJECTED' && (
                  <button onClick={() => moderate(j.id, 'REJECTED')} className="btn-danger !py-1.5 !px-3 !text-xs">Reject</button>
                )}
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
};
