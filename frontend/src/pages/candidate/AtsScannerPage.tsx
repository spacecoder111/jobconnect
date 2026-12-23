import React, { useEffect, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import {
  Sparkles,
  Upload,
  Loader2,
  CheckCircle2,
  AlertTriangle,
  Wand2,
  Crown,
  History,
  FileText,
} from 'lucide-react';
import { atsApi, jobApi, resumeApi } from '../../api/services';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { ScoreGauge } from '../../components/ScoreGauge';
import { extractErrorMessage, formatTimeAgo } from '../../utils/format';
import type { AtsScan, Job, Resume } from '../../types';

export const AtsScannerPage: React.FC = () => {
  const { user, refreshUser } = useAuth();
  const { success, error } = useToast();
  const [searchParams] = useSearchParams();

  const [resumes, setResumes] = useState<Resume[]>([]);
  const [jobs, setJobs] = useState<Job[]>([]);
  const [history, setHistory] = useState<AtsScan[]>([]);
  const [result, setResult] = useState<AtsScan | null>(null);

  const [mode, setMode] = useState<'upload' | 'saved'>('upload');
  const [file, setFile] = useState<File | null>(null);
  const [resumeId, setResumeId] = useState<number | ''>('');
  const [jdMode, setJdMode] = useState<'job' | 'paste'>(searchParams.get('jobId') ? 'job' : 'paste');
  const [jobId, setJobId] = useState<string>(searchParams.get('jobId') || '');
  const [jobDescription, setJobDescription] = useState('');
  const [scanning, setScanning] = useState(false);

  // AI bullet rewriter
  const [bullets, setBullets] = useState('');
  const [rewriting, setRewriting] = useState(false);
  const [rewritten, setRewritten] = useState('');

  useEffect(() => {
    resumeApi.list().then((r) => {
      setResumes(r.data.data);
      const primary = r.data.data.find((x) => x.primary) || r.data.data[0];
      if (primary) setResumeId(primary.id);
    }).catch(() => {});
    jobApi.search({ size: 30 }).then((r) => setJobs(r.data.data.content)).catch(() => {});
    atsApi.history().then((r) => setHistory(r.data.data)).catch(() => {});
  }, []);

  const handleScan = async (e: React.FormEvent) => {
    e.preventDefault();
    if (mode === 'upload' && !file) {
      error('Please choose a .pdf resume file');
      return;
    }
    if (mode === 'saved' && !resumeId) {
      error('Please select a saved resume');
      return;
    }
    if (jdMode === 'job' && !jobId) {
      error('Please choose a target job');
      return;
    }
    if (jdMode === 'paste' && jobDescription.trim().length < 30) {
      error('Paste a job description (at least 30 characters)');
      return;
    }

    setScanning(true);
    try {
      const resp = await atsApi.scan({
        file: mode === 'upload' ? file! : undefined,
        resumeId: mode === 'saved' ? Number(resumeId) : undefined,
        jobId: jdMode === 'job' ? Number(jobId) : undefined,
        jobDescription: jdMode === 'paste' ? jobDescription : undefined,
      });
      setResult(resp.data.data);
      setHistory((prev) => [resp.data.data, ...prev]);
      await refreshUser();
      success(`ATS scan complete! Score: ${resp.data.data.overallScore}/100`);
    } catch (err) {
      error(extractErrorMessage(err));
    } finally {
      setScanning(false);
    }
  };

  const handleRewrite = async () => {
    if (!bullets.trim()) {
      error('Paste one or more resume bullets to rewrite');
      return;
    }
    setRewriting(true);
    try {
      const resp = await atsApi.rewriteBullets({
        bulletText: bullets,
        targetRole: jobs.find((j) => String(j.id) === jobId)?.title,
        jobDescription: jdMode === 'paste' ? jobDescription : undefined,
      });
      setRewritten(resp.data.data.content);
      success('Bullets rewritten with AI!');
    } catch (err) {
      error(extractErrorMessage(err));
    } finally {
      setRewriting(false);
    }
  };

  const freeLeft = user?.isPro ? 'Unlimited' : `${Math.max(0, (user?.monthlyAtsScansLimit ?? 3) - (user?.monthlyAtsScansUsed ?? 0))} left this month`;

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-end justify-between gap-3">
        <div>
          <h1 className="text-2xl font-extrabold tracking-tight text-slate-900 sm:text-3xl">ATS Resume Scanner</h1>
          <p className="mt-0.5 text-sm text-slate-500">
            Real Apache PDFBox parsing + deterministic TF-IDF keyword, section &amp; quantification audit
          </p>
        </div>
        <div className="flex items-center gap-2">
          <Link to="/cover-letter" className="btn-secondary !py-1.5 !px-3 !text-xs">
            <Wand2 className="h-3.5 w-3.5 text-indigo-600" /> AI Studio
          </Link>
          <span className={`rounded-full px-3 py-1 text-xs font-bold ${user?.isPro ? 'bg-amber-50 text-amber-700 border border-amber-200' : 'bg-brand-50 text-brand-700 border border-brand-200'}`}>
            {user?.isPro ? 'PRO • Unlimited Scans' : `Free Scans: ${freeLeft}`}
          </span>
          {!user?.isPro && (
            <Link to="/billing" className="btn-primary !py-1.5 !px-3 !text-xs">
              <Crown className="h-3.5 w-3.5" /> Upgrade
            </Link>
          )}
        </div>
      </div>

      <div className="grid gap-6 lg:grid-cols-12">
        {/* Form */}
        <form onSubmit={handleScan} className="card space-y-5 p-5 lg:col-span-5">
          <div>
            <label className="label">1. Your Resume</label>
            <div className="mb-3 grid grid-cols-2 gap-2">
              <button type="button" onClick={() => setMode('upload')} className={`rounded-lg border px-3 py-2 text-xs font-semibold ${mode === 'upload' ? 'border-brand-600 bg-brand-50 text-brand-700' : 'border-slate-200 text-slate-600'}`}>
                Upload PDF
              </button>
              <button type="button" onClick={() => setMode('saved')} className={`rounded-lg border px-3 py-2 text-xs font-semibold ${mode === 'saved' ? 'border-brand-600 bg-brand-50 text-brand-700' : 'border-slate-200 text-slate-600'}`}>
                Saved Resume ({resumes.length})
              </button>
            </div>

            {mode === 'upload' ? (
              <label className="flex cursor-pointer flex-col items-center justify-center rounded-xl border-2 border-dashed border-slate-300 bg-slate-50 p-6 text-center transition hover:border-brand-400 hover:bg-brand-50/40">
                <Upload className="h-7 w-7 text-brand-600" />
                <span className="mt-2 text-sm font-semibold text-slate-700">
                  {file ? file.name : 'Tap to choose PDF resume (max 5MB)'}
                </span>
                <input type="file" accept=".pdf,application/pdf" className="hidden" onChange={(e) => setFile(e.target.files?.[0] || null)} />
              </label>
            ) : (
              <select value={resumeId} onChange={(e) => setResumeId(Number(e.target.value))} className="input">
                <option value="">Select a saved resume…</option>
                {resumes.map((r) => (
                  <option key={r.id} value={r.id}>{r.title} ({r.sourceType})</option>
                ))}
              </select>
            )}
          </div>

          <div>
            <label className="label">2. Target Job Description</label>
            <div className="mb-3 grid grid-cols-2 gap-2">
              <button type="button" onClick={() => setJdMode('paste')} className={`rounded-lg border px-3 py-2 text-xs font-semibold ${jdMode === 'paste' ? 'border-brand-600 bg-brand-50 text-brand-700' : 'border-slate-200 text-slate-600'}`}>
                Paste Any JD
              </button>
              <button type="button" onClick={() => setJdMode('job')} className={`rounded-lg border px-3 py-2 text-xs font-semibold ${jdMode === 'job' ? 'border-brand-600 bg-brand-50 text-brand-700' : 'border-slate-200 text-slate-600'}`}>
                Pick Listed Job
              </button>
            </div>

            {jdMode === 'paste' ? (
              <textarea
                rows={7}
                value={jobDescription}
                onChange={(e) => setJobDescription(e.target.value)}
                placeholder="Paste the full job description here (skills, requirements, responsibilities)…"
                className="input"
              />
            ) : (
              <select value={jobId} onChange={(e) => setJobId(e.target.value)} className="input">
                <option value="">Choose a JobConnect listing…</option>
                {jobs.map((j) => (
                  <option key={j.id} value={j.id}>{j.title} — {j.companyName}</option>
                ))}
              </select>
            )}
          </div>

          <button type="submit" disabled={scanning} className="btn-primary w-full !py-3">
            {scanning ? <Loader2 className="h-4 w-4 animate-spin" /> : <Sparkles className="h-4 w-4" />}
            {scanning ? 'Analyzing PDF with ATS Engine…' : 'Run ATS Scan'}
          </button>
        </form>

        {/* Results Panel */}
        <div className="space-y-5 lg:col-span-7">
          {result ? (
            <div className="card animate-fade-in space-y-6 p-5 sm:p-7">
              <div className="flex flex-col items-center gap-6 sm:flex-row">
                <ScoreGauge score={result.overallScore} size={136} />
                <div className="w-full flex-1 space-y-3">
                  <div>
                    <h2 className="text-lg font-extrabold text-slate-900">{result.resumeFilename}</h2>
                    {result.jobTitle && <p className="text-xs font-medium text-slate-500">Compared against: {result.jobTitle}</p>}
                  </div>
                  {[
                    { label: 'Keyword Match', value: result.keywordScore, color: 'bg-brand-600' },
                    { label: 'Formatting & Contact', value: result.formattingScore, color: 'bg-indigo-600' },
                    { label: 'Section Coverage', value: result.sectionScore, color: 'bg-emerald-600' },
                    { label: 'Quantified Impact', value: result.quantificationScore, color: 'bg-amber-500' },
                  ].map((bar) => (
                    <div key={bar.label}>
                      <div className="mb-1 flex justify-between text-xs font-semibold">
                        <span className="text-slate-600">{bar.label}</span>
                        <span className="tabular-nums text-slate-900">{bar.value}%</span>
                      </div>
                      <div className="h-2 overflow-hidden rounded-full bg-slate-100">
                        <div className={`h-full rounded-full ${bar.color} transition-all duration-700`} style={{ width: `${bar.value}%` }} />
                      </div>
                    </div>
                  ))}
                </div>
              </div>

              <div className="grid gap-4 sm:grid-cols-2">
                <div className="rounded-xl border border-emerald-200 bg-emerald-50/50 p-4">
                  <h3 className="mb-2 flex items-center gap-1.5 text-xs font-bold uppercase tracking-wide text-emerald-800">
                    <CheckCircle2 className="h-4 w-4" /> Matched Keywords ({result.matchedKeywords.length})
                  </h3>
                  <div className="flex flex-wrap gap-1.5">
                    {result.matchedKeywords.length ? (
                      result.matchedKeywords.map((kw) => (
                        <span key={kw} className="rounded-full bg-white px-2.5 py-0.5 text-xs font-medium text-emerald-700 border border-emerald-200">{kw}</span>
                      ))
                    ) : (
                      <span className="text-xs text-slate-500">No direct matches detected</span>
                    )}
                  </div>
                </div>
                <div className="rounded-xl border border-rose-200 bg-rose-50/50 p-4">
                  <h3 className="mb-2 flex items-center gap-1.5 text-xs font-bold uppercase tracking-wide text-rose-800">
                    <AlertTriangle className="h-4 w-4" /> Missing Keywords ({result.missingKeywords.length})
                  </h3>
                  <div className="flex flex-wrap gap-1.5">
                    {result.missingKeywords.length ? (
                      result.missingKeywords.map((kw) => (
                        <span key={kw} className="rounded-full bg-white px-2.5 py-0.5 text-xs font-medium text-rose-700 border border-rose-200">{kw}</span>
                      ))
                    ) : (
                      <span className="text-xs text-emerald-700 font-medium">Great! You covered every key term.</span>
                    )}
                  </div>
                </div>
              </div>

              {result.suggestions.length > 0 && (
                <div>
                  <h3 className="mb-2.5 text-sm font-bold text-slate-900">Actionable Improvements</h3>
                  <div className="space-y-2.5">
                    {result.suggestions.map((sug, i) => (
                      <div key={i} className="rounded-xl border border-slate-200 bg-slate-50/70 p-3.5">
                        <div className="flex items-center gap-2">
                          <span className={`rounded px-1.5 py-0.5 text-[10px] font-bold ${
                            sug.severity === 'HIGH' ? 'bg-rose-100 text-rose-700' : sug.severity === 'MEDIUM' ? 'bg-amber-100 text-amber-700' : 'bg-blue-100 text-blue-700'
                          }`}>
                            {sug.severity}
                          </span>
                          <p className="text-sm font-bold text-slate-900">{sug.title}</p>
                        </div>
                        <p className="mt-1 text-xs leading-relaxed text-slate-600">{sug.detail}</p>
                      </div>
                    ))}
                  </div>
                </div>
              )}
            </div>
          ) : (
            <div className="card flex flex-col items-center justify-center py-14 text-center">
              <FileText className="h-12 w-12 text-slate-300" />
              <h3 className="mt-3 text-base font-bold text-slate-800">Ready to scan your resume</h3>
              <p className="mt-1 max-w-sm text-xs text-slate-500">
                Upload your PDF resume and paste a job description to see your real ATS score and exact missing keywords.
              </p>
            </div>
          )}

          {/* AI Bullet Rewriter */}
          <div className="card p-5">
            <div className="flex items-center justify-between gap-2">
              <h3 className="flex items-center gap-2 text-base font-bold text-slate-900">
                <Wand2 className="h-4 w-4 text-brand-600" /> AI Bullet Point Rewriter
              </h3>
              <span className="rounded-full bg-amber-50 px-2 py-0.5 text-[10px] font-bold text-amber-700 border border-amber-200">PRO</span>
            </div>
            <p className="mt-1 text-xs text-slate-500">
              Paste weak experience bullets below and let Gemini / OpenAI transform them into quantified ATS achievements.
            </p>
            <textarea
              rows={3}
              value={bullets}
              onChange={(e) => setBullets(e.target.value)}
              placeholder="- Worked on backend APIs for user login and improved database speed"
              className="input mt-3"
            />
            <button onClick={handleRewrite} disabled={rewriting} className="btn-secondary mt-3">
              {rewriting ? <Loader2 className="h-4 w-4 animate-spin" /> : <Wand2 className="h-4 w-4 text-brand-600" />}
              {rewriting ? 'Rewriting…' : 'Rewrite Bullets with AI'}
            </button>
            {rewritten && (
              <div className="mt-4 rounded-xl border border-brand-200 bg-brand-50/50 p-4 text-sm whitespace-pre-line leading-relaxed text-slate-800">
                {rewritten}
              </div>
            )}
          </div>
        </div>
      </div>

      {/* Scan History */}
      {history.length > 0 && (
        <div className="card p-5">
          <h3 className="mb-3 flex items-center gap-2 text-sm font-bold text-slate-900">
            <History className="h-4 w-4 text-slate-500" /> Recent Scans
          </h3>
          <div className="divide-y divide-slate-100">
            {history.slice(0, 8).map((h) => (
              <button
                key={h.id}
                onClick={() => setResult(h)}
                className="flex w-full items-center justify-between gap-3 py-2.5 text-left transition hover:bg-slate-50 rounded-lg px-2"
              >
                <div className="min-w-0">
                  <p className="truncate text-sm font-semibold text-slate-800">{h.resumeFilename}</p>
                  <p className="text-xs text-slate-500">{h.jobTitle || 'Custom JD'} • {formatTimeAgo(h.createdAt)}</p>
                </div>
                <span className={`shrink-0 rounded-full px-2.5 py-0.5 text-xs font-extrabold tabular-nums ${
                  h.overallScore >= 75 ? 'bg-emerald-50 text-emerald-700' : h.overallScore >= 50 ? 'bg-amber-50 text-amber-700' : 'bg-rose-50 text-rose-700'
                }`}>
                  {h.overallScore}/100
                </span>
              </button>
            ))}
          </div>
        </div>
      )}
    </div>
  );
};
