import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { PlusCircle, Briefcase, Users, CheckCircle2, Calendar, Award, AlertCircle } from 'lucide-react';
import { applicationApi } from '../../api/services';
import { useToast } from '../../context/ToastContext';
import { extractErrorMessage } from '../../utils/format';
import type { RecruiterStats } from '../../types';

export const RecruiterDashboardPage: React.FC = () => {
  const { error } = useToast();
  const [stats, setStats] = useState<RecruiterStats | null>(null);

  useEffect(() => {
    applicationApi.recruiterStats().then((r) => setStats(r.data.data)).catch((e) => error(extractErrorMessage(e)));
  }, [error]);

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-extrabold tracking-tight text-slate-900 sm:text-3xl">Recruiter Dashboard</h1>
          <p className="text-sm text-slate-500">Post roles and review ATS-ranked applicants in real time.</p>
        </div>
        <Link to="/recruiter/post-job" className="btn-primary">
          <PlusCircle className="h-4 w-4" /> Post a Job
        </Link>
      </div>

      {stats && !stats.companyVerified && (
        <div className="flex items-start gap-2.5 rounded-xl border border-amber-200 bg-amber-50 p-4 text-sm text-amber-900">
          <AlertCircle className="mt-0.5 h-5 w-5 shrink-0 text-amber-600" />
          <div>
            <strong>Company verification pending.</strong> Complete your{' '}
            <Link to="/profile" className="font-bold underline">company profile</Link> so an admin can verify your employer badge.
          </div>
        </div>
      )}

      <div className="grid grid-cols-2 gap-4 lg:grid-cols-3">
        {[
          { label: 'Active Jobs', value: stats?.activeJobs ?? 0, icon: Briefcase, color: 'text-blue-600 bg-blue-50' },
          { label: 'Total Applicants', value: stats?.totalApplications ?? 0, icon: Users, color: 'text-indigo-600 bg-indigo-50' },
          { label: 'Shortlisted', value: stats?.shortlistedCount ?? 0, icon: CheckCircle2, color: 'text-emerald-600 bg-emerald-50' },
          { label: 'Interviews Scheduled', value: stats?.interviewCount ?? 0, icon: Calendar, color: 'text-amber-600 bg-amber-50' },
          { label: 'Offers Extended', value: stats?.offeredCount ?? 0, icon: Award, color: 'text-purple-600 bg-purple-50' },
          { label: 'Total Posted', value: stats?.totalJobs ?? 0, icon: Briefcase, color: 'text-slate-600 bg-slate-100' },
        ].map(({ label, value, icon: Icon, color }) => (
          <div key={label} className="card p-5">
            <div className={`mb-3 flex h-10 w-10 items-center justify-center rounded-xl ${color}`}>
              <Icon className="h-5 w-5" />
            </div>
            <p className="text-2xl font-extrabold tabular-nums text-slate-900">{value}</p>
            <p className="text-xs font-medium text-slate-500">{label}</p>
          </div>
        ))}
      </div>

      <div className="grid gap-4 sm:grid-cols-2">
        <Link to="/recruiter/jobs" className="card p-5 transition hover:border-brand-300">
          <h3 className="font-bold text-slate-900">Manage Jobs &amp; Pipelines →</h3>
          <p className="mt-1 text-xs text-slate-500">View applicants sorted by ATS score, download PDFs, and schedule interviews.</p>
        </Link>
        <Link to="/recruiter/post-job" className="card p-5 transition hover:border-brand-300">
          <h3 className="font-bold text-slate-900">Create New Opening →</h3>
          <p className="mt-1 text-xs text-slate-500">Add custom screening questions, salary bands, and required skills.</p>
        </Link>
      </div>
    </div>
  );
};
