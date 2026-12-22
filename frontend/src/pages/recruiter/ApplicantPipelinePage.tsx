import React, { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { ArrowLeft, Crown, Download, Loader2, Mail, Send } from 'lucide-react';
import { applicationApi, resumeApi } from '../../api/services';
import { useToast } from '../../context/ToastContext';
import { extractErrorMessage, formatLabel, formatTimeAgo, triggerBlobDownload } from '../../utils/format';
import type { Application, ApplicationStatus } from '../../types';

const STAGES: ApplicationStatus[] = ['APPLIED', 'SHORTLISTED', 'INTERVIEW', 'OFFERED', 'REJECTED'];

export const ApplicantPipelinePage: React.FC = () => {
  const { id } = useParams<{ id: string }>();
  const jobId = Number(id);
  const { success, error } = useToast();

  const [apps, setApps] = useState<Application[]>([]);
  const [loading, setLoading] = useState(true);
  const [selected, setSelected] = useState<Application | null>(null);
  const [statusDraft, setStatusDraft] = useState<ApplicationStatus>('APPLIED');
  const [interviewDraft, setInterviewDraft] = useState('');
  const [notesDraft, setNotesDraft] = useState('');
  const [updating, setUpdating] = useState(false);

  useEffect(() => {
    setLoading(true);
    applicationApi
      .jobApplicants(jobId)
      .then((r) => {
        setApps(r.data.data);
        if (r.data.data.length > 0) selectApp(r.data.data[0]);
      })
      .catch((e) => error(extractErrorMessage(e)))
      .finally(() => setLoading(false));
  }, [jobId, error]);

  const selectApp = (a: Application) => {
    setSelected(a);
    setStatusDraft(a.status);
    setInterviewDraft(a.interviewDetails || '');
    setNotesDraft(a.recruiterNotes || '');
  };

  const handleUpdate = async () => {
    if (!selected) return;
    setUpdating(true);
    try {
      const resp = await applicationApi.updateStatus(selected.id, {
        status: statusDraft,
        interviewDetails: interviewDraft,
        recruiterNotes: notesDraft,
      });
      setApps((prev) => prev.map((a) => (a.id === selected.id ? resp.data.data : a)));
      setSelected(resp.data.data);
      success('Status updated & candidate notified via email!');
    } catch (e) {
      error(extractErrorMessage(e));
    } finally {
      setUpdating(false);
    }
  };

  const downloadResume = async (app: Application) => {
    try {
      const resp = await resumeApi.download(app.resumeId);
      triggerBlobDownload(resp.data, `${app.candidateName.replace(/\s+/g, '_')}_Resume.pdf`);
    } catch (e) {
      error(extractErrorMessage(e));
    }
  };

  return (
    <div className="space-y-5">
      <Link to="/recruiter/jobs" className="inline-flex items-center gap-1.5 text-sm font-semibold text-slate-600 hover:text-slate-900">
        <ArrowLeft className="h-4 w-4" /> Back to Jobs
      </Link>
      <div>
        <h1 className="text-2xl font-extrabold tracking-tight text-slate-900">ATS-Ranked Applicant Pipeline</h1>
        <p className="text-sm text-slate-500">Automatically sorted highest ATS score first.</p>
      </div>

      {loading ? (
        <div className="card h-64 animate-pulse bg-slate-100" />
      ) : apps.length === 0 ? (
        <div className="card py-14 text-center text-sm text-slate-500">No applications received for this role yet.</div>
      ) : (
        <div className="grid gap-5 lg:grid-cols-12">
          <div className="space-y-2.5 lg:col-span-5">
            {apps.map((a) => (
              <button
                key={a.id}
                onClick={() => selectApp(a)}
                className={`card w-full p-4 text-left transition ${
                  selected?.id === a.id ? 'border-2 border-brand-600 bg-brand-50/30' : 'hover:border-slate-300'
                }`}
              >
                <div className="flex items-start justify-between gap-2">
                  <div>
                    <div className="flex items-center gap-1.5">
                      <span className="font-bold text-slate-900">{a.candidateName}</span>
                      {a.candidateIsPro && (
                        <span className="inline-flex items-center gap-0.5 rounded-full bg-amber-100 px-1.5 py-0.5 text-[10px] font-bold text-amber-800">
                          <Crown className="h-2.5 w-2.5" /> PRO
                        </span>
                      )}
                    </div>
                    <p className="text-xs text-slate-500">{a.candidateHeadline || a.candidateEmail}</p>
                  </div>
                  <span className={`shrink-0 rounded-full px-2.5 py-0.5 text-xs font-extrabold tabular-nums ${
                    a.atsScore >= 75 ? 'bg-emerald-50 text-emerald-700' : a.atsScore >= 50 ? 'bg-amber-50 text-amber-700' : 'bg-rose-50 text-rose-700'
                  }`}>
                    {a.atsScore}%
                  </span>
                </div>
                <div className="mt-2 flex items-center justify-between text-[11px] text-slate-500">
                  <span className="font-semibold text-slate-700">{formatLabel(a.status)}</span>
                  <span>{formatTimeAgo(a.appliedAt)}</span>
                </div>
              </button>
            ))}
          </div>

          {selected && (
            <div className="card space-y-5 p-5 sm:p-6 lg:col-span-7">
              <div className="flex flex-wrap items-start justify-between gap-3 border-b border-slate-100 pb-4">
                <div>
                  <h2 className="flex items-center gap-2 text-xl font-extrabold text-slate-900">
                    {selected.candidateName}
                    {selected.candidateIsPro && (
                      <span className="inline-flex items-center gap-1 rounded-full border border-amber-200 bg-amber-50 px-2.5 py-0.5 text-xs font-bold text-amber-700">
                        <Crown className="h-3.5 w-3.5" /> Verified Pro Applicant
                      </span>
                    )}
                  </h2>
                  <p className="mt-0.5 flex items-center gap-2 text-xs text-slate-500">
                    <Mail className="h-3.5 w-3.5" /> {selected.candidateEmail}
                    {selected.candidatePhone ? ` • ${selected.candidatePhone}` : ''}
                  </p>
                </div>
                <button onClick={() => downloadResume(selected)} className="btn-secondary !py-2">
                  <Download className="h-4 w-4" /> Download Resume PDF
                </button>
              </div>

              <div className="grid gap-3 sm:grid-cols-2">
                <div className="rounded-xl border border-emerald-200 bg-emerald-50/50 p-3.5">
                  <p className="mb-1.5 text-[11px] font-bold uppercase text-emerald-800">Matched Skills ({selected.matchedKeywords.length})</p>
                  <div className="flex flex-wrap gap-1">
                    {selected.matchedKeywords.map((s) => <span key={s} className="rounded bg-white px-2 py-0.5 text-[11px] text-emerald-700 border border-emerald-200">{s}</span>)}
                  </div>
                </div>
                <div className="rounded-xl border border-rose-200 bg-rose-50/50 p-3.5">
                  <p className="mb-1.5 text-[11px] font-bold uppercase text-rose-800">Missing Skills ({selected.missingKeywords.length})</p>
                  <div className="flex flex-wrap gap-1">
                    {selected.missingKeywords.map((s) => <span key={s} className="rounded bg-white px-2 py-0.5 text-[11px] text-rose-700 border border-rose-200">{s}</span>)}
                  </div>
                </div>
              </div>

              {Object.keys(selected.screeningAnswers || {}).length > 0 && (
                <div className="space-y-2 rounded-xl bg-slate-50 p-4 border border-slate-200">
                  <p className="text-xs font-bold uppercase text-slate-500">Screening Answers</p>
                  {Object.entries(selected.screeningAnswers).map(([q, ans]) => (
                    <div key={q} className="text-xs">
                      <p className="font-semibold text-slate-800">{q}</p>
                      <p className="mt-0.5 text-slate-600">{ans}</p>
                    </div>
                  ))}
                </div>
              )}

              {selected.coverLetter && (
                <div>
                  <p className="label">Cover Letter</p>
                  <p className="whitespace-pre-line rounded-xl bg-slate-50 p-3.5 text-xs leading-relaxed text-slate-700">{selected.coverLetter}</p>
                </div>
              )}

              <div className="space-y-3 border-t border-slate-100 pt-4">
                <div>
                  <label className="label">Pipeline Stage</label>
                  <select className="input" value={statusDraft} onChange={(e) => setStatusDraft(e.target.value as ApplicationStatus)}>
                    {STAGES.map((st) => <option key={st} value={st}>{formatLabel(st)}</option>)}
                  </select>
                </div>
                <div>
                  <label className="label">Interview Details / Message to Candidate (emailed automatically)</label>
                  <textarea rows={2} className="input" value={interviewDraft} onChange={(e) => setInterviewDraft(e.target.value)} placeholder="e.g. Google Meet link, date/time IST, interviewer name…" />
                </div>
                <div>
                  <label className="label">Internal Recruiter Notes</label>
                  <textarea rows={2} className="input" value={notesDraft} onChange={(e) => setNotesDraft(e.target.value)} placeholder="Private evaluation notes…" />
                </div>
                <button onClick={handleUpdate} disabled={updating} className="btn-primary w-full">
                  {updating ? <Loader2 className="h-4 w-4 animate-spin" /> : <Send className="h-4 w-4" />}
                  Update Stage &amp; Notify Candidate
                </button>
              </div>
            </div>
          )}
        </div>
      )}
    </div>
  );
};
