import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Users, PlusCircle, Trash2, Eye } from 'lucide-react';
import { applicationApi, jobApi } from '../../api/services';
import { useToast } from '../../context/ToastContext';
import { extractErrorMessage, formatLabel, formatTimeAgo } from '../../utils/format';
import type { Job } from '../../types';

export const ManageJobsPage: React.FC = () => {
  const { error, success } = useToast();
  const [jobs, setJobs] = useState<Job[]>([]);
  const [loading, setLoading] = useState(true);

  const load = () => {
    setLoading(true);
    applicationApi.recruiterJobs()
      .then((r) => setJobs(r.data.data))
      .catch((e) => error(extractErrorMessage(e)))
      .finally(() => setLoading(false));
  };

  useEffect(() => {
    load();
  }, []); // eslint-disable-line react-hooks/exhaustive-deps

  const handleDelete = async (jobId: number) => {
    if (!confirm('Delete this job posting and all its applications?')) return;
    try {
      await jobApi.delete(jobId);
      setJobs((prev) => prev.filter((j) => j.id !== jobId));
      success('Job deleted');
    } catch (e) {
      error(extractErrorMessage(e));
    }
  };

  return (
    <div className="space-y-5">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-extrabold tracking-tight text-slate-900">Manage Jobs</h1>
          <p className="text-sm text-slate-500">Click Applicants to open each role's ATS-ranked pipeline.</p>
        </div>
        <Link to="/recruiter/post-job" className="btn-primary">
          <PlusCircle className="h-4 w-4" /> Post Job
        </Link>
      </div>

      {loading ? (
        <div className="card h-48 animate-pulse bg-slate-100" />
      ) : jobs.length === 0 ? (
        <div className="card py-14 text-center">
          <p className="font-bold text-slate-700">You haven't posted any jobs yet.</p>
          <Link to="/recruiter/post-job" className="btn-primary mt-4">Post Your First Job</Link>
        </div>
      ) : (
        <div className="space-y-3">
          {jobs.map((job) => (
            <div key={job.id} className="card flex flex-wrap items-center justify-between gap-4 p-5">
              <div>
                <div className="flex items-center gap-2">
                  <span className={`rounded-full px-2 py-0.5 text-[10.5px] font-bold ${
                    job.status === 'ACTIVE' ? 'bg-emerald-50 text-emerald-700' : 'bg-slate-100 text-slate-600'
                  }`}>
                    {job.status}
                  </span>
                  <span className="text-xs text-slate-400">Posted {formatTimeAgo(job.createdAt)}</span>
                </div>
                <h2 className="mt-1 text-base font-bold text-slate-900">{job.title}</h2>
                <p className="text-xs text-slate-500">
                  {job.location} • {formatLabel(job.workMode)} • {job.viewsCount} views
                </p>
              </div>
              <div className="flex items-center gap-2">
                <Link to={`/recruiter/jobs/${job.id}/applicants`} className="btn-primary !py-2 !px-3.5 !text-xs">
                  <Users className="h-3.5 w-3.5" /> Applicants ({job.applicationCount})
                </Link>
                <Link to={`/jobs/${job.id}`} className="btn-secondary !p-2" title="View public posting">
                  <Eye className="h-4 w-4" />
                </Link>
                <button onClick={() => handleDelete(job.id)} className="btn-secondary !p-2 text-rose-600 hover:bg-rose-50" title="Delete job">
                  <Trash2 className="h-4 w-4" />
                </button>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
};
