import React, { useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import {
  ArrowLeft,
  Bookmark,
  CheckCircle2,
  MapPin,
  IndianRupee,
  Clock,
  Sparkles,
  Loader2,
  FileText,
  X,
  Building2,
  ExternalLink,
  Wand2,
} from 'lucide-react';
import { applicationApi, jobApi, resumeApi } from '../../api/services';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { extractErrorMessage, formatDate, formatLabel, formatSalary } from '../../utils/format';
import type { Job, Resume } from '../../types';

export const JobDetailsPage: React.FC = () => {
  const { id } = useParams<{ id: string }>();
  const jobId = Number(id);
  const { user } = useAuth();
  const { success, error, info } = useToast();
  const navigate = useNavigate();

  const [job, setJob] = useState<Job | null>(null);
  const [loading, setLoading] = useState(true);
  const [resumes, setResumes] = useState<Resume[]>([]);
  const [applyOpen, setApplyOpen] = useState(false);

  const [selectedResumeId, setSelectedResumeId] = useState<number | ''>('');
  const [coverLetter, setCoverLetter] = useState('');
  const [answers, setAnswers] = useState<Record<string, string>>({});
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    setLoading(true);
    jobApi
      .getById(jobId)
      .then((r) => setJob(r.data.data))
      .catch((e) => error(extractErrorMessage(e, 'Job not found')))
      .finally(() => setLoading(false));
  }, [jobId, error]);

  const openApplyModal = async () => {
    if (!user) {
      info('Please sign in to apply');
      navigate('/login', { state: { from: `/jobs/${jobId}` } });
      return;
    }
    try {
      const resp = await resumeApi.list();
      setResumes(resp.data.data);
      const primary = resp.data.data.find((r) => r.primary) || resp.data.data[0];
      setSelectedResumeId(primary ? primary.id : '');
      setApplyOpen(true);
    } catch (e) {
      error(extractErrorMessage(e));
    }
  };

  const handleApply = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!selectedResumeId) {
      error('Please select or upload a resume first');
      return;
    }
    setSubmitting(true);
    try {
      const resp = await applicationApi.apply(jobId, {
        resumeId: Number(selectedResumeId),
        coverLetter: coverLetter.trim() || undefined,
        screeningAnswers: answers,
      });
      setJob((prev) => (prev ? { ...prev, applied: true, applicationCount: prev.applicationCount + 1 } : prev));
      setApplyOpen(false);
      success(`Applied! Your ATS match score is ${resp.data.data.atsScore}/100.`);
    } catch (err) {
      error(extractErrorMessage(err));
    } finally {
      setSubmitting(false);
    }
  };

  const handleSave = async () => {
    if (!user) {
      info('Sign in to save jobs');
      return;
    }
    try {
      const resp = await jobApi.toggleSave(jobId);
      setJob((prev) => (prev ? { ...prev, saved: resp.data.data.saved } : prev));
      success(resp.data.data.saved ? 'Job saved' : 'Removed from saved jobs');
    } catch (err) {
      error(extractErrorMessage(err));
    }
  };

  if (loading) {
    return <div className="card h-96 animate-pulse bg-slate-100" />;
  }
  if (!job) {
    return (
      <div className="card py-14 text-center">
        <p className="font-semibold text-slate-700">Job listing not found.</p>
        <Link to="/jobs" className="btn-secondary mt-4">Back to Jobs</Link>
      </div>
    );
  }

  return (
    <div className="space-y-5">
      <Link to="/jobs" className="inline-flex items-center gap-1.5 text-sm font-semibold text-slate-600 hover:text-slate-900">
        <ArrowLeft className="h-4 w-4" /> Back to Jobs
      </Link>

      <div className="grid gap-5 lg:grid-cols-3">
        <div className="space-y-5 lg:col-span-2">
          <div className="card p-5 sm:p-7">
            <div className="flex flex-wrap items-start justify-between gap-3">
              <div>
                <div className="flex items-center gap-1.5 text-sm font-semibold text-brand-700">
                  <Building2 className="h-4 w-4" /> {job.companyName}
                  {job.companyVerified && (
                    <span className="inline-flex items-center gap-1 rounded-full bg-emerald-50 px-2 py-0.5 text-[11px] font-bold text-emerald-700">
                      <CheckCircle2 className="h-3 w-3" /> Verified
                    </span>
                  )}
                </div>
                <h1 className="mt-1.5 text-2xl font-extrabold tracking-tight text-slate-900 sm:text-3xl">{job.title}</h1>
              </div>
              <button onClick={handleSave} className="btn-secondary !px-3 !py-2">
                <Bookmark className={`h-4 w-4 ${job.saved ? 'fill-brand-600 text-brand-600' : ''}`} />
                {job.saved ? 'Saved' : 'Save'}
              </button>
            </div>

            <div className="mt-4 flex flex-wrap gap-2 text-xs font-semibold">
              <span className="rounded-lg bg-blue-50 px-2.5 py-1 text-blue-700">{formatLabel(job.workMode)}</span>
              <span className="rounded-lg bg-slate-100 px-2.5 py-1 text-slate-700">{formatLabel(job.jobType)}</span>
              <span className="inline-flex items-center gap-1 rounded-lg bg-slate-100 px-2.5 py-1 text-slate-700">
                <MapPin className="h-3.5 w-3.5" /> {job.location}
              </span>
              <span className="inline-flex items-center gap-1 rounded-lg bg-emerald-50 px-2.5 py-1 text-emerald-700">
                <IndianRupee className="h-3.5 w-3.5" /> {formatSalary(job.minSalary, job.maxSalary, job.currency)}
              </span>
              <span className="rounded-lg bg-slate-100 px-2.5 py-1 text-slate-700">
                Exp: {job.experienceMin}–{job.experienceMax ?? '+'} yrs
              </span>
            </div>

            <div className="mt-6 space-y-5 border-t border-slate-100 pt-5">
              <div>
                <h2 className="text-base font-bold text-slate-900">About the Role</h2>
                <p className="mt-2 whitespace-pre-line text-sm leading-relaxed text-slate-700">{job.description}</p>
              </div>

              {job.requirements && (
                <div>
                  <h2 className="text-base font-bold text-slate-900">Requirements</h2>
                  <p className="mt-2 whitespace-pre-line text-sm leading-relaxed text-slate-700">{job.requirements}</p>
                </div>
              )}

              <div>
                <h2 className="text-base font-bold text-slate-900">Required Skills</h2>
                <div className="mt-2 flex flex-wrap gap-1.5">
                  {job.skills.map((skill) => (
                    <span key={skill} className="rounded-full border border-brand-200 bg-brand-50 px-3 py-1 text-xs font-semibold text-brand-700">
                      {skill}
                    </span>
                  ))}
                </div>
              </div>
            </div>
          </div>
        </div>

        {/* Sticky Sidebar Action Card */}
        <div className="space-y-4">
          <div className="card space-y-3 p-5 lg:sticky lg:top-20">
            {job.external && job.externalUrl ? (
              <>
                <a
                  href={job.externalUrl}
                  target="_blank"
                  rel="noopener noreferrer"
                  className="btn-primary w-full !py-3"
                >
                  Apply on Official Site <ExternalLink className="h-4 w-4" />
                </a>
                <p className="text-center text-[11px] text-slate-500">
                  Live listing synced from <strong>{job.source}</strong>
                </p>
              </>
            ) : job.applied ? (
              <div className="rounded-xl border border-emerald-200 bg-emerald-50 p-3.5 text-center text-sm font-bold text-emerald-800">
                <CheckCircle2 className="mx-auto mb-1 h-5 w-5 text-emerald-600" />
                Already Applied
              </div>
            ) : (
              <button onClick={openApplyModal} className="btn-primary w-full !py-3">
                Apply Now
              </button>
            )}

            <Link to={`/ats-scanner?jobId=${job.id}`} className="btn-secondary w-full">
              <Sparkles className="h-4 w-4 text-brand-600" /> Check My ATS Score
            </Link>

            <Link to="/cover-letter" className="btn-secondary w-full">
              <Wand2 className="h-4 w-4 text-indigo-600" /> Write AI Cover Letter
            </Link>

            <div className="space-y-2 border-t border-slate-100 pt-3 text-xs text-slate-500">
              <p className="flex items-center justify-between">
                <span>Applications</span>
                <span className="font-semibold text-slate-800">{job.applicationCount}</span>
              </p>
              <p className="flex items-center justify-between">
                <span>Views</span>
                <span className="font-semibold text-slate-800">{job.viewsCount}</span>
              </p>
              <p className="flex items-center justify-between">
                <span className="flex items-center gap-1"><Clock className="h-3.5 w-3.5" /> Deadline</span>
                <span className="font-semibold text-slate-800">{formatDate(job.deadline)}</span>
              </p>
            </div>

            {job.companyDescription && (
              <div className="border-t border-slate-100 pt-3">
                <h3 className="text-xs font-bold uppercase tracking-wide text-slate-500">About {job.companyName}</h3>
                <p className="mt-1.5 text-xs leading-relaxed text-slate-600">{job.companyDescription}</p>
                {job.companyWebsite && (
                  <a href={job.companyWebsite} target="_blank" rel="noreferrer" className="mt-2 inline-block text-xs font-semibold text-brand-600 hover:underline">
                    Visit website →
                  </a>
                )}
              </div>
            )}
          </div>
        </div>
      </div>

      {/* Apply Modal */}
      {applyOpen && (
        <div className="fixed inset-0 z-50 flex items-end justify-center bg-slate-900/50 p-0 backdrop-blur-sm sm:items-center sm:p-4">
          <div className="max-h-[92vh] w-full max-w-lg overflow-y-auto rounded-t-3xl bg-white p-5 shadow-2xl sm:rounded-2xl sm:p-6">
            <div className="mb-4 flex items-center justify-between">
              <h2 className="text-lg font-extrabold text-slate-900">Apply to {job.companyName}</h2>
              <button onClick={() => setApplyOpen(false)} className="rounded-lg p-1.5 text-slate-400 hover:bg-slate-100">
                <X className="h-5 w-5" />
              </button>
            </div>

            {resumes.length === 0 ? (
              <div className="rounded-xl border border-amber-200 bg-amber-50 p-5 text-center">
                <FileText className="mx-auto h-8 w-8 text-amber-500" />
                <p className="mt-2 text-sm font-bold text-amber-900">You need a resume to apply</p>
                <p className="mt-1 text-xs text-amber-800">Build an ATS-friendly resume or upload your PDF in seconds.</p>
                <Link to="/resume-builder" className="btn-primary mt-4">Go to Resume Builder</Link>
              </div>
            ) : (
              <form onSubmit={handleApply} className="space-y-4">
                <div>
                  <label className="label">Select Resume</label>
                  <select
                    value={selectedResumeId}
                    onChange={(e) => setSelectedResumeId(Number(e.target.value))}
                    className="input"
                    required
                  >
                    {resumes.map((r) => (
                      <option key={r.id} value={r.id}>
                        {r.title} ({r.sourceType}) {r.primary ? '• Primary' : ''}
                      </option>
                    ))}
                  </select>
                </div>

                {job.screeningQuestions.map((q, idx) => (
                  <div key={idx}>
                    <label className="label normal-case tracking-normal text-slate-700">{q}</label>
                    <input
                      className="input"
                      value={answers[q] || ''}
                      onChange={(e) => setAnswers((prev) => ({ ...prev, [q]: e.target.value }))}
                      placeholder="Your answer…"
                      required
                    />
                  </div>
                ))}

                <div>
                  <label className="label">Cover Letter (optional)</label>
                  <textarea
                    rows={4}
                    className="input"
                    value={coverLetter}
                    onChange={(e) => setCoverLetter(e.target.value)}
                    placeholder="Briefly explain why you're a great fit for this role…"
                  />
                </div>

                <button type="submit" disabled={submitting} className="btn-primary w-full !py-3">
                  {submitting && <Loader2 className="h-4 w-4 animate-spin" />}
                  {submitting ? 'Submitting & Calculating ATS Score…' : 'Submit Application'}
                </button>
              </form>
            )}
          </div>
        </div>
      )}
    </div>
  );
};
