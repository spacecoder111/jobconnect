import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Bookmark, CheckCircle2, Clock, Briefcase, MapPin } from 'lucide-react';
import { applicationApi, jobApi } from '../../api/services';
import { useToast } from '../../context/ToastContext';
import { extractErrorMessage, formatLabel, formatSalary, formatTimeAgo } from '../../utils/format';
import type { Application, Job } from '../../types';

const STATUS_STYLE: Record<string, string> = {
  APPLIED: 'bg-blue-50 text-blue-700 border-blue-200',
  SHORTLISTED: 'bg-indigo-50 text-indigo-700 border-indigo-200',
  INTERVIEW: 'bg-amber-50 text-amber-700 border-amber-200',
  OFFERED: 'bg-emerald-50 text-emerald-700 border-emerald-200',
  REJECTED: 'bg-rose-50 text-rose-700 border-rose-200',
};

export const MyApplicationsPage: React.FC = () => {
  const { error, success } = useToast();
  const [tab, setTab] = useState<'applied' | 'saved'>('applied');
  const [apps, setApps] = useState<Application[]>([]);
  const [saved, setSaved] = useState<Job[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    setLoading(true);
    Promise.all([applicationApi.myApplications(), jobApi.saved()])
      .then(([a, s]) => {
        setApps(a.data.data);
        setSaved(s.data.data);
      })
      .catch((e) => error(extractErrorMessage(e)))
      .finally(() => setLoading(false));
  }, [error]);

  const unsave = async (jobId: number) => {
    try {
      await jobApi.toggleSave(jobId);
      setSaved((prev) => prev.filter((j) => j.id !== jobId));
      success('Removed from saved jobs');
    } catch (e) {
      error(extractErrorMessage(e));
    }
  };

  return (
    <div className="space-y-5">
      <div>
        <h1 className="text-2xl font-extrabold tracking-tight text-slate-900">My Activity</h1>
        <p className="text-sm text-slate-500">Track applications, ATS match scores, interviews, and saved roles.</p>
      </div>

      <div className="inline-flex rounded-xl border border-slate-200 bg-white p-1">
        <button
          onClick={() => setTab('applied')}
          className={`rounded-lg px-4 py-2 text-sm font-semibold transition ${tab === 'applied' ? 'bg-brand-600 text-white' : 'text-slate-600 hover:bg-slate-50'}`}
        >
          Applied ({apps.length})
        </button>
        <button
          onClick={() => setTab('saved')}
          className={`rounded-lg px-4 py-2 text-sm font-semibold transition ${tab === 'saved' ? 'bg-brand-600 text-white' : 'text-slate-600 hover:bg-slate-50'}`}
        >
          Saved ({saved.length})
        </button>
      </div>

      {loading ? (
        <div className="card h-48 animate-pulse bg-slate-100" />
      ) : tab === 'applied' ? (
        apps.length === 0 ? (
          <div className="card py-14 text-center">
            <Briefcase className="mx-auto h-10 w-10 text-slate-300" />
            <p className="mt-3 font-bold text-slate-800">No applications yet</p>
            <Link to="/jobs" className="btn-primary mt-4">Browse Jobs</Link>
          </div>
        ) : (
          <div className="space-y-3">
            {apps.map((app) => (
              <div key={app.id} className="card p-5">
                <div className="flex flex-wrap items-start justify-between gap-3">
                  <div>
                    <div className="flex items-center gap-1.5 text-xs font-semibold text-slate-500">
                      {app.companyName} {app.companyVerified && <CheckCircle2 className="h-3.5 w-3.5 text-emerald-500" />}
                    </div>
                    <Link to={`/jobs/${app.jobId}`} className="mt-0.5 block text-base font-bold text-slate-900 hover:text-brand-700">
                      {app.jobTitle}
                    </Link>
                    <p className="mt-1 flex items-center gap-3 text-xs text-slate-500">
                      <span className="flex items-center gap-1"><MapPin className="h-3.5 w-3.5" />{app.location}</span>
                      <span className="flex items-center gap-1"><Clock className="h-3.5 w-3.5" />Applied {formatTimeAgo(app.appliedAt)}</span>
                    </p>
                  </div>
                  <div className="flex items-center gap-2">
                    <span className="rounded-full bg-slate-100 px-2.5 py-1 text-xs font-bold tabular-nums text-slate-700">
                      ATS {app.atsScore}/100
                    </span>
                    <span className={`rounded-full border px-2.5 py-1 text-xs font-bold ${STATUS_STYLE[app.status] || ''}`}>
                      {formatLabel(app.status)}
                    </span>
                  </div>
                </div>
                {app.interviewDetails && (
                  <div className="mt-3 rounded-xl border border-amber-200 bg-amber-50 p-3 text-xs text-amber-900">
                    <strong>Interview / Next Steps:</strong> {app.interviewDetails}
                  </div>
                )}
              </div>
            ))}
          </div>
        )
      ) : saved.length === 0 ? (
        <div className="card py-14 text-center">
          <Bookmark className="mx-auto h-10 w-10 text-slate-300" />
          <p className="mt-3 font-bold text-slate-800">No saved jobs yet</p>
          <Link to="/jobs" className="btn-secondary mt-4">Explore Jobs</Link>
        </div>
      ) : (
        <div className="grid gap-4 md:grid-cols-2">
          {saved.map((job) => (
            <div key={job.id} className="card flex flex-col justify-between p-5">
              <div>
                <p className="text-xs font-semibold text-slate-500">{job.companyName}</p>
                <Link to={`/jobs/${job.id}`} className="mt-0.5 block text-base font-bold text-slate-900 hover:text-brand-700">
                  {job.title}
                </Link>
                <p className="mt-1 text-xs text-slate-600">{job.location} • {formatSalary(job.minSalary, job.maxSalary, job.currency)}</p>
              </div>
              <div className="mt-4 flex items-center justify-between border-t border-slate-100 pt-3">
                <button onClick={() => unsave(job.id)} className="text-xs font-semibold text-rose-600 hover:underline">Remove</button>
                <Link to={`/jobs/${job.id}`} className="text-xs font-bold text-brand-600 hover:underline">View &amp; Apply →</Link>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
};
