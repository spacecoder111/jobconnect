import React, { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  Search,
  MapPin,
  Briefcase,
  Bookmark,
  CheckCircle2,
  SlidersHorizontal,
  IndianRupee,
  Clock,
  X,
  ExternalLink,
  RefreshCw,
} from 'lucide-react';
import { jobApi } from '../../api/services';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { formatLabel, formatSalary, formatTimeAgo, extractErrorMessage } from '../../utils/format';
import type { Job, JobType, WorkMode } from '../../types';

const SOURCE_BADGE: Record<string, { label: string; cls: string }> = {
  REMOTIVE: { label: 'Remotive', cls: 'bg-indigo-50 text-indigo-700 border-indigo-200' },
  JOBICY: { label: 'Jobicy', cls: 'bg-emerald-50 text-emerald-700 border-emerald-200' },
  ARBEITNOW: { label: 'Arbeitnow', cls: 'bg-amber-50 text-amber-700 border-amber-200' },
  DIRECT: { label: 'Direct Employer', cls: 'bg-blue-50 text-blue-700 border-blue-200' },
};

export const JobFeedPage: React.FC = () => {
  const { user } = useAuth();
  const { success, error, info } = useToast();

  const [jobs, setJobs] = useState<Job[]>([]);
  const [total, setTotal] = useState(0);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [loading, setLoading] = useState(true);
  const [showFilters, setShowFilters] = useState(false);
  const [lastSyncedAt, setLastSyncedAt] = useState<string | null>(null);

  const [keyword, setKeyword] = useState('');
  const [location, setLocation] = useState('');
  const [workMode, setWorkMode] = useState<WorkMode | ''>('');
  const [jobType, setJobType] = useState<JobType | ''>('');
  const [source, setSource] = useState('');
  const [minSalary, setMinSalary] = useState('');
  const [maxExperience, setMaxExperience] = useState('');
  const [postedWithinDays, setPostedWithinDays] = useState('');

  const fetchJobs = useCallback(
    async (pageNum = 0, overrides?: {
      keyword?: string;
      location?: string;
      workMode?: WorkMode | '';
      jobType?: JobType | '';
      source?: string;
      minSalary?: string;
      maxExperience?: string;
      postedWithinDays?: string;
    }) => {
      const kw = overrides ? overrides.keyword ?? '' : keyword;
      const loc = overrides ? overrides.location ?? '' : location;
      const wm = overrides ? overrides.workMode ?? '' : workMode;
      const jt = overrides ? overrides.jobType ?? '' : jobType;
      const src = overrides ? overrides.source ?? '' : source;
      const sal = overrides ? overrides.minSalary ?? '' : minSalary;
      const exp = overrides ? overrides.maxExperience ?? '' : maxExperience;
      const days = overrides ? overrides.postedWithinDays ?? '' : postedWithinDays;

      setLoading(true);
      try {
        const resp = await jobApi.search({
          keyword: kw.trim() || undefined,
          location: loc.trim() || undefined,
          workMode: wm,
          jobType: jt,
          source: src || undefined,
          minSalary: sal ? Number(sal) : undefined,
          maxExperience: exp !== '' ? Number(exp) : undefined,
          postedWithinDays: days ? Number(days) : undefined,
          page: pageNum,
          size: 12,
        });
        setJobs(resp.data.data.content);
        setTotal(resp.data.data.totalElements);
        setPage(resp.data.data.page);
        setTotalPages(resp.data.data.totalPages);
      } catch (err) {
        error(extractErrorMessage(err, 'Failed to load jobs'));
      } finally {
        setLoading(false);
      }
    },
    [keyword, location, workMode, jobType, source, minSalary, maxExperience, postedWithinDays, error]
  );

  useEffect(() => {
    fetchJobs(0);
  }, [workMode, jobType, source, postedWithinDays]); // eslint-disable-line react-hooks/exhaustive-deps

  useEffect(() => {
    jobApi.syncStatus().then((r) => setLastSyncedAt(r.data.data.lastSyncedAt || null)).catch(() => {});
  }, []);

  const handleSearch = (e: React.FormEvent) => {
    e.preventDefault();
    fetchJobs(0);
    setShowFilters(false);
  };

  // Pass explicit empty overrides to avoid stale React state closures
  const handleClear = () => {
    setKeyword('');
    setLocation('');
    setWorkMode('');
    setJobType('');
    setSource('');
    setMinSalary('');
    setMaxExperience('');
    setPostedWithinDays('');
    fetchJobs(0, {
      keyword: '',
      location: '',
      workMode: '',
      jobType: '',
      source: '',
      minSalary: '',
      maxExperience: '',
      postedWithinDays: '',
    });
  };

  const handleToggleSave = async (jobId: number) => {
    if (!user) {
      info('Sign in to bookmark jobs');
      return;
    }
    try {
      const resp = await jobApi.toggleSave(jobId);
      const saved = resp.data.data.saved;
      setJobs((prev) => prev.map((j) => (j.id === jobId ? { ...j, saved } : j)));
      success(saved ? 'Saved to bookmarks' : 'Removed from saved jobs');
    } catch (err) {
      error(extractErrorMessage(err));
    }
  };

  return (
    <div className="space-y-5">
      <div className="flex flex-wrap items-end justify-between gap-3">
        <div>
          <h1 className="text-2xl font-extrabold tracking-tight text-slate-900 sm:text-3xl">Explore Live Jobs</h1>
          <p className="mt-0.5 flex flex-wrap items-center gap-2 text-sm text-slate-500">
            <span>{total} real active opening{total === 1 ? '' : 's'}</span>
            <span className="inline-flex items-center gap-1 rounded-full border border-emerald-200 bg-emerald-50 px-2 py-0.5 text-[11px] font-semibold text-emerald-700">
              <RefreshCw className="h-3 w-3" />
              Auto-synced {lastSyncedAt ? formatTimeAgo(lastSyncedAt) : 'every 6h'}
            </span>
          </p>
        </div>
        <button onClick={() => setShowFilters(!showFilters)} className="btn-secondary md:hidden">
          <SlidersHorizontal className="h-4 w-4" /> Filters
        </button>
      </div>

      {/* Search Bar */}
      <form onSubmit={handleSearch} className="card p-3 sm:p-4">
        <div className="grid gap-3 md:grid-cols-12">
          <div className="relative md:col-span-5">
            <Search className="absolute left-3.5 top-3 h-4 w-4 text-slate-400" />
            <input
              value={keyword}
              onChange={(e) => setKeyword(e.target.value)}
              placeholder="Role, skill, or company (e.g. React, Java, Python)"
              className="input pl-10"
            />
          </div>
          <div className="relative md:col-span-4">
            <MapPin className="absolute left-3.5 top-3 h-4 w-4 text-slate-400" />
            <input
              value={location}
              onChange={(e) => setLocation(e.target.value)}
              placeholder="City, Country, or Remote"
              className="input pl-10"
            />
          </div>
          <div className="flex gap-2 md:col-span-3">
            <button type="submit" className="btn-primary flex-1">Search</button>
            <button type="button" onClick={handleClear} className="btn-secondary !px-3" title="Reset all filters">
              <X className="h-4 w-4" />
            </button>
          </div>
        </div>

        {/* Filter Chips */}
        <div className={`mt-3 grid gap-2.5 border-t border-slate-100 pt-3 sm:grid-cols-2 md:grid-cols-6 ${showFilters ? 'grid' : 'hidden md:grid'}`}>
          <select value={source} onChange={(e) => setSource(e.target.value)} className="input !py-2 text-xs">
            <option value="">All Platforms</option>
            <option value="REMOTIVE">Remotive</option>
            <option value="JOBICY">Jobicy</option>
            <option value="ARBEITNOW">Arbeitnow</option>
            <option value="DIRECT">Direct Employers</option>
          </select>
          <select value={workMode} onChange={(e) => setWorkMode(e.target.value as WorkMode | '')} className="input !py-2 text-xs">
            <option value="">All Work Modes</option>
            <option value="REMOTE">Remote</option>
            <option value="HYBRID">Hybrid</option>
            <option value="ONSITE">On-site</option>
          </select>
          <select value={jobType} onChange={(e) => setJobType(e.target.value as JobType | '')} className="input !py-2 text-xs">
            <option value="">All Job Types</option>
            <option value="FULL_TIME">Full Time</option>
            <option value="INTERNSHIP">Internship</option>
            <option value="CONTRACT">Contract</option>
            <option value="PART_TIME">Part Time</option>
          </select>
          <input
            type="number"
            min={0}
            value={minSalary}
            onChange={(e) => setMinSalary(e.target.value)}
            placeholder="Min salary"
            className="input !py-2 text-xs"
          />
          <input
            type="number"
            min={0}
            value={maxExperience}
            onChange={(e) => setMaxExperience(e.target.value)}
            placeholder="Your exp (yrs)"
            className="input !py-2 text-xs"
          />
          <select value={postedWithinDays} onChange={(e) => setPostedWithinDays(e.target.value)} className="input !py-2 text-xs">
            <option value="">Any Date Posted</option>
            <option value="1">Last 24 hours</option>
            <option value="7">Last 7 days</option>
            <option value="30">Last 30 days</option>
          </select>
        </div>
      </form>

      {/* Job Cards */}
      {loading ? (
        <div className="grid gap-4 md:grid-cols-2 lg:grid-cols-3">
          {Array.from({ length: 6 }).map((_, i) => (
            <div key={i} className="card h-52 animate-pulse bg-slate-100/80 p-5" />
          ))}
        </div>
      ) : jobs.length === 0 ? (
        <div className="card py-14 text-center">
          <Briefcase className="mx-auto h-10 w-10 text-slate-300" />
          <h3 className="mt-3 text-base font-bold text-slate-800">No matching jobs found</h3>
          <p className="mt-1 text-sm text-slate-500">Try broadening your keywords or clearing active filters.</p>
          <button onClick={handleClear} className="btn-secondary mt-4">Clear Filters</button>
        </div>
      ) : (
        <div className="grid gap-4 md:grid-cols-2 lg:grid-cols-3">
          {jobs.map((job) => {
            const badge = SOURCE_BADGE[job.source] || SOURCE_BADGE.DIRECT;
            return (
              <div key={job.id} className="card group flex flex-col justify-between p-5 transition hover:border-brand-200 hover:shadow-md">
                <div>
                  <div className="flex items-start justify-between gap-2">
                    <div className="min-w-0">
                      <div className="flex flex-wrap items-center gap-1.5">
                        <span className="truncate text-xs font-semibold text-slate-500">{job.companyName}</span>
                        {job.companyVerified && <CheckCircle2 className="h-3.5 w-3.5 shrink-0 text-emerald-500" />}
                        <span className={`rounded-full border px-2 py-0.5 text-[10px] font-bold ${badge.cls}`}>
                          {badge.label}
                        </span>
                      </div>
                      <Link
                        to={`/jobs/${job.id}`}
                        className="mt-1 block text-base font-bold leading-snug text-slate-900 group-hover:text-brand-700"
                      >
                        {job.title}
                      </Link>
                    </div>
                    <button
                      onClick={() => handleToggleSave(job.id)}
                      className={`rounded-lg p-1.5 transition ${
                        job.saved ? 'bg-brand-50 text-brand-600' : 'text-slate-400 hover:bg-slate-100 hover:text-slate-700'
                      }`}
                      title={job.saved ? 'Remove bookmark' : 'Save job'}
                    >
                      <Bookmark className={`h-4 w-4 ${job.saved ? 'fill-current' : ''}`} />
                    </button>
                  </div>

                  <div className="mt-3 flex flex-wrap gap-1.5 text-[11px] font-semibold">
                    <span className="rounded-md bg-blue-50 px-2 py-0.5 text-blue-700">{formatLabel(job.workMode)}</span>
                    <span className="rounded-md bg-slate-100 px-2 py-0.5 text-slate-700">{formatLabel(job.jobType)}</span>
                  </div>

                  <div className="mt-3 space-y-1 text-xs text-slate-600">
                    <p className="flex items-center gap-1.5 truncate"><MapPin className="h-3.5 w-3.5 shrink-0 text-slate-400" />{job.location}</p>
                    {(job.minSalary || job.maxSalary) && (
                      <p className="flex items-center gap-1.5 font-semibold text-slate-800">
                        <IndianRupee className="h-3.5 w-3.5 text-emerald-600" />
                        {formatSalary(job.minSalary, job.maxSalary, job.currency)}
                      </p>
                    )}
                  </div>

                  <div className="mt-3 flex flex-wrap gap-1">
                    {job.skills.slice(0, 4).map((skill) => (
                      <span key={skill} className="rounded-full border border-slate-200 bg-slate-50 px-2 py-0.5 text-[10.5px] font-medium text-slate-600">
                        {skill}
                      </span>
                    ))}
                    {job.skills.length > 4 && (
                      <span className="px-1.5 py-0.5 text-[10.5px] font-medium text-slate-400">
                        +{job.skills.length - 4}
                      </span>
                    )}
                  </div>
                </div>

                <div className="mt-4 flex items-center justify-between border-t border-slate-100 pt-3">
                  <span className="flex items-center gap-1 text-[11px] text-slate-400">
                    <Clock className="h-3 w-3" /> {formatTimeAgo(job.createdAt)}
                  </span>
                  <div className="flex items-center gap-2">
                    {job.applied && (
                      <span className="rounded-full bg-emerald-50 px-2 py-0.5 text-[11px] font-bold text-emerald-700">
                        Applied
                      </span>
                    )}
                    <Link to={`/jobs/${job.id}`} className="inline-flex items-center gap-1 text-xs font-bold text-brand-600 hover:underline">
                      {job.external ? (
                        <>View &amp; Apply <ExternalLink className="h-3 w-3" /></>
                      ) : (
                        <>View &amp; Apply →</>
                      )}
                    </Link>
                  </div>
                </div>
              </div>
            );
          })}
        </div>
      )}

      {totalPages > 1 && (
        <div className="flex items-center justify-center gap-2 pt-2">
          <button onClick={() => fetchJobs(page - 1)} disabled={page === 0} className="btn-secondary !py-2">
            Previous
          </button>
          <span className="px-3 text-xs font-semibold text-slate-600">
            Page {page + 1} of {totalPages}
          </span>
          <button onClick={() => fetchJobs(page + 1)} disabled={page + 1 >= totalPages} className="btn-secondary !py-2">
            Next
          </button>
        </div>
      )}
    </div>
  );
};
