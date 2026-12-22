import React, { useEffect, useState } from 'react';
import { Sparkles, Loader2, Copy, MessageSquare, FileSignature } from 'lucide-react';
import { atsApi, jobApi, resumeApi } from '../../api/services';
import { useToast } from '../../context/ToastContext';
import { extractErrorMessage } from '../../utils/format';
import type { Job, Resume } from '../../types';

export const CoverLetterPage: React.FC = () => {
  const { success, error } = useToast();
  const [tab, setTab] = useState<'letter' | 'interview'>('letter');
  const [jobs, setJobs] = useState<Job[]>([]);
  const [resumes, setResumes] = useState<Resume[]>([]);
  const [jobId, setJobId] = useState('');
  const [resumeId, setResumeId] = useState('');
  const [jobTitle, setJobTitle] = useState('');
  const [companyName, setCompanyName] = useState('');
  const [jobDescription, setJobDescription] = useState('');
  const [tone, setTone] = useState('confident and professional');
  const [loading, setLoading] = useState(false);
  const [output, setOutput] = useState('');

  useEffect(() => {
    jobApi.search({ size: 25 }).then((r) => setJobs(r.data.data.content)).catch(() => {});
    resumeApi.list().then((r) => setResumes(r.data.data)).catch(() => {});
  }, []);

  const handleGenerate = async (e: React.FormEvent) => {
    e.preventDefault();
    setLoading(true);
    try {
      const resp = tab === 'letter'
        ? await atsApi.coverLetter({
            jobId: jobId ? Number(jobId) : undefined,
            resumeId: resumeId ? Number(resumeId) : undefined,
            jobTitle, companyName, jobDescription, tone,
          })
        : await atsApi.interviewQuestions({
            jobId: jobId ? Number(jobId) : undefined,
            jobTitle, jobDescription,
          });
      setOutput(resp.data.data.content);
      success(tab === 'letter' ? 'Cover letter ready!' : 'Interview prep generated!');
    } catch (err) {
      error(extractErrorMessage(err));
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="space-y-5">
      <div>
        <h1 className="text-2xl font-extrabold tracking-tight text-slate-900">AI Career Studio</h1>
        <p className="text-sm text-slate-500">Generate tailored cover letters and role-specific interview prep (Pro feature).</p>
      </div>

      <div className="inline-flex rounded-xl border border-slate-200 bg-white p-1">
        <button onClick={() => { setTab('letter'); setOutput(''); }} className={`flex items-center gap-1.5 rounded-lg px-4 py-2 text-sm font-semibold ${tab === 'letter' ? 'bg-brand-600 text-white' : 'text-slate-600'}`}>
          <FileSignature className="h-4 w-4" /> Cover Letter
        </button>
        <button onClick={() => { setTab('interview'); setOutput(''); }} className={`flex items-center gap-1.5 rounded-lg px-4 py-2 text-sm font-semibold ${tab === 'interview' ? 'bg-brand-600 text-white' : 'text-slate-600'}`}>
          <MessageSquare className="h-4 w-4" /> Interview Prep
        </button>
      </div>

      <div className="grid gap-6 lg:grid-cols-2">
        <form onSubmit={handleGenerate} className="card space-y-4 p-5">
          <div>
            <label className="label">Target Listed Job (optional)</label>
            <select value={jobId} onChange={(e) => setJobId(e.target.value)} className="input">
              <option value="">Custom job details below</option>
              {jobs.map((j) => <option key={j.id} value={j.id}>{j.title} — {j.companyName}</option>)}
            </select>
          </div>
          {!jobId && (
            <>
              <div className="grid gap-3 sm:grid-cols-2">
                <input placeholder="Job Title" value={jobTitle} onChange={(e) => setJobTitle(e.target.value)} className="input" />
                <input placeholder="Company Name" value={companyName} onChange={(e) => setCompanyName(e.target.value)} className="input" />
              </div>
              <textarea rows={4} placeholder="Paste job description…" value={jobDescription} onChange={(e) => setJobDescription(e.target.value)} className="input" />
            </>
          )}
          {tab === 'letter' && (
            <>
              <div>
                <label className="label">Base Resume</label>
                <select value={resumeId} onChange={(e) => setResumeId(e.target.value)} className="input">
                  <option value="">None (use job details only)</option>
                  {resumes.map((r) => <option key={r.id} value={r.id}>{r.title}</option>)}
                </select>
              </div>
              <div>
                <label className="label">Tone</label>
                <select value={tone} onChange={(e) => setTone(e.target.value)} className="input">
                  <option value="confident and professional">Confident &amp; Professional</option>
                  <option value="concise and direct">Concise &amp; Direct</option>
                  <option value="warm and enthusiastic">Warm &amp; Enthusiastic</option>
                </select>
              </div>
            </>
          )}
          <button type="submit" disabled={loading} className="btn-primary w-full">
            {loading ? <Loader2 className="h-4 w-4 animate-spin" /> : <Sparkles className="h-4 w-4" />}
            {loading ? 'Generating…' : tab === 'letter' ? 'Generate Cover Letter' : 'Generate Interview Questions'}
          </button>
        </form>

        <div className="card flex flex-col p-5">
          <div className="mb-3 flex items-center justify-between">
            <h3 className="text-sm font-bold text-slate-900">AI Output</h3>
            {output && (
              <button onClick={() => { navigator.clipboard.writeText(output); success('Copied to clipboard!'); }} className="btn-secondary !py-1 !px-2.5 !text-xs">
                <Copy className="h-3.5 w-3.5" /> Copy
              </button>
            )}
          </div>
          {output ? (
            <div className="flex-1 whitespace-pre-line rounded-xl bg-slate-50 p-4 text-sm leading-relaxed text-slate-800 border border-slate-200">
              {output}
            </div>
          ) : (
            <div className="flex flex-1 items-center justify-center rounded-xl border border-dashed border-slate-200 p-8 text-center text-xs text-slate-400">
              Generated output will appear here. Requires GEMINI_API_KEY or OPENAI_API_KEY in backend environment.
            </div>
          )}
        </div>
      </div>
    </div>
  );
};
