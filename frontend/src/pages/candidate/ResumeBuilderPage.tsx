import React, { useEffect, useState } from 'react';
import {
  FileText,
  Download,
  Upload,
  Save,
  Plus,
  Trash2,
  Eye,
  X,
  Loader2,
  CheckCircle2,
  Sparkles,
} from 'lucide-react';
import { resumeApi } from '../../api/services';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { ResumePreview } from '../../components/ResumePreview';
import { extractErrorMessage, triggerBlobDownload } from '../../utils/format';
import type { Resume, ResumeContent } from '../../types';

const EMPTY_CONTENT: ResumeContent = {
  fullName: '',
  email: '',
  phone: '',
  location: '',
  headline: '',
  linkedinUrl: '',
  githubUrl: '',
  portfolioUrl: '',
  summary: '',
  skills: [],
  experience: [{ role: '', company: '', location: '', startDate: '', endDate: '', current: false, bullets: [''] }],
  projects: [{ name: '', techStack: '', link: '', bullets: [''] }],
  education: [{ degree: '', institution: '', location: '', graduationYear: '', grade: '' }],
  certifications: [],
};

const STEPS = ['Personal', 'Summary & Skills', 'Experience', 'Projects', 'Education & Certs'];

export const ResumeBuilderPage: React.FC = () => {
  const { user } = useAuth();
  const { success, error } = useToast();

  const [resumes, setResumes] = useState<Resume[]>([]);
  const [selectedId, setSelectedId] = useState<number | null>(null);
  const [title, setTitle] = useState('Software Engineer Resume');
  const [content, setContent] = useState<ResumeContent>({
    ...EMPTY_CONTENT,
    fullName: user?.fullName || '',
    email: user?.email || '',
    phone: user?.phone || '',
    location: user?.location || '',
    headline: user?.headline || '',
    skills: user?.skillsCsv ? user.skillsCsv.split(',').map((s) => s.trim()).filter(Boolean) : [],
  });
  const [skillsInput, setSkillsInput] = useState(user?.skillsCsv || '');
  const [step, setStep] = useState(0);
  const [saving, setSaving] = useState(false);
  const [uploading, setUploading] = useState(false);
  const [previewOpen, setPreviewOpen] = useState(false);

  const loadResumes = async () => {
    try {
      const resp = await resumeApi.list();
      setResumes(resp.data.data);
      const built = resp.data.data.find((r) => r.sourceType === 'BUILT');
      if (built && built.content && !selectedId) {
        selectResume(built);
      }
    } catch (e) {
      error(extractErrorMessage(e));
    }
  };

  useEffect(() => {
    loadResumes();
  }, []); // eslint-disable-line react-hooks/exhaustive-deps

  const selectResume = (r: Resume) => {
    setSelectedId(r.id);
    setTitle(r.title);
    if (r.content) {
      setContent({
        ...EMPTY_CONTENT,
        ...r.content,
        skills: r.content.skills || [],
        experience: r.content.experience?.length ? r.content.experience : EMPTY_CONTENT.experience,
        projects: r.content.projects?.length ? r.content.projects : EMPTY_CONTENT.projects,
        education: r.content.education?.length ? r.content.education : EMPTY_CONTENT.education,
        certifications: r.content.certifications || [],
      });
      setSkillsInput((r.content.skills || []).join(', '));
    }
  };

  const handleNewResume = () => {
    setSelectedId(null);
    setTitle('New ATS Resume');
    setContent({
      ...EMPTY_CONTENT,
      fullName: user?.fullName || '',
      email: user?.email || '',
      phone: user?.phone || '',
      location: user?.location || '',
      headline: user?.headline || '',
    });
    setSkillsInput('');
    setStep(0);
  };

  const handleSave = async () => {
    const parsedSkills = skillsInput.split(',').map((s) => s.trim()).filter(Boolean);
    const payload = { title: title.trim() || 'My Resume', content: { ...content, skills: parsedSkills }, primary: true };
    setSaving(true);
    try {
      const resp = selectedId
        ? await resumeApi.update(selectedId, payload)
        : await resumeApi.create(payload);
      setSelectedId(resp.data.data.id);
      setContent((prev) => ({ ...prev, skills: parsedSkills }));
      await loadResumes();
      success('Resume saved to database!');
    } catch (e) {
      error(extractErrorMessage(e));
    } finally {
      setSaving(false);
    }
  };

  const handleUploadPdf = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    setUploading(true);
    try {
      const resp = await resumeApi.upload(file, file.name.replace(/\.pdf$/i, ''), true);
      success('PDF uploaded & parsed via Apache PDFBox!');
      await loadResumes();
      setSelectedId(resp.data.data.id);
    } catch (err) {
      error(extractErrorMessage(err));
    } finally {
      setUploading(false);
      e.target.value = '';
    }
  };

  const handleDownload = async (rId: number, name: string) => {
    try {
      const resp = await resumeApi.download(rId);
      triggerBlobDownload(resp.data, `${name.replace(/\s+/g, '_')}.pdf`);
      success('PDF downloaded!');
    } catch (e) {
      error(extractErrorMessage(e));
    }
  };

  const handleDelete = async (rId: number) => {
    try {
      await resumeApi.delete(rId);
      if (selectedId === rId) handleNewResume();
      await loadResumes();
      success('Resume deleted');
    } catch (e) {
      error(extractErrorMessage(e));
    }
  };

  const previewContent: ResumeContent = {
    ...content,
    skills: skillsInput.split(',').map((s) => s.trim()).filter(Boolean),
  };

  return (
    <div className="space-y-5">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-extrabold tracking-tight text-slate-900 sm:text-3xl">ATS Resume Builder</h1>
          <p className="text-sm text-slate-500">Build, auto-save, upload PDFs, and export selectable-text ATS PDFs.</p>
        </div>
        <div className="flex flex-wrap gap-2">
          <label className="btn-secondary cursor-pointer">
            {uploading ? <Loader2 className="h-4 w-4 animate-spin" /> : <Upload className="h-4 w-4" />}
            Upload PDF
            <input type="file" accept=".pdf,application/pdf" className="hidden" onChange={handleUploadPdf} />
          </label>
          <button onClick={() => setPreviewOpen(true)} className="btn-secondary lg:hidden">
            <Eye className="h-4 w-4" /> Preview
          </button>
          <button onClick={handleSave} disabled={saving} className="btn-primary">
            {saving ? <Loader2 className="h-4 w-4 animate-spin" /> : <Save className="h-4 w-4" />}
            Save Resume
          </button>
        </div>
      </div>

      {/* Saved Resumes Bar */}
      {resumes.length > 0 && (
        <div className="flex gap-2.5 overflow-x-auto pb-1">
          {resumes.map((r) => (
            <div
              key={r.id}
              className={`flex shrink-0 items-center gap-2 rounded-xl border px-3 py-2 text-xs font-semibold transition ${
                selectedId === r.id ? 'border-brand-600 bg-brand-50 text-brand-700' : 'border-slate-200 bg-white text-slate-700'
              }`}
            >
              <button onClick={() => selectResume(r)} className="flex items-center gap-1.5">
                <FileText className="h-3.5 w-3.5" />
                <span>{r.title}</span>
                {r.primary && <CheckCircle2 className="h-3 w-3 text-emerald-600" />}
              </button>
              <button onClick={() => handleDownload(r.id, r.title)} title="Download PDF" className="text-slate-500 hover:text-brand-600">
                <Download className="h-3.5 w-3.5" />
              </button>
              <button onClick={() => handleDelete(r.id)} title="Delete" className="text-slate-400 hover:text-rose-600">
                <Trash2 className="h-3.5 w-3.5" />
              </button>
            </div>
          ))}
          <button onClick={handleNewResume} className="flex shrink-0 items-center gap-1 rounded-xl border border-dashed border-slate-300 bg-white px-3 py-2 text-xs font-semibold text-slate-600 hover:border-brand-400 hover:text-brand-600">
            <Plus className="h-3.5 w-3.5" /> New
          </button>
        </div>
      )}

      {/* Main Split Editor */}
      <div className="grid gap-6 lg:grid-cols-12">
        <div className="card space-y-5 p-5 lg:col-span-6">
          <div>
            <label className="label">Resume Title</label>
            <input value={title} onChange={(e) => setTitle(e.target.value)} className="input" placeholder="e.g. Backend Java Resume 2026" />
          </div>

          {/* Stepper Pills */}
          <div className="flex gap-1.5 overflow-x-auto pb-1">
            {STEPS.map((label, idx) => (
              <button
                key={label}
                onClick={() => setStep(idx)}
                className={`shrink-0 rounded-lg px-3 py-1.5 text-xs font-bold transition ${
                  step === idx ? 'bg-slate-900 text-white' : 'bg-slate-100 text-slate-600 hover:bg-slate-200'
                }`}
              >
                {idx + 1}. {label}
              </button>
            ))}
          </div>

          {step === 0 && (
            <div className="grid gap-3 sm:grid-cols-2">
              <div className="sm:col-span-2">
                <label className="label">Full Name</label>
                <input value={content.fullName} onChange={(e) => setContent({ ...content, fullName: e.target.value })} className="input" />
              </div>
              <div className="sm:col-span-2">
                <label className="label">Target Headline</label>
                <input value={content.headline} onChange={(e) => setContent({ ...content, headline: e.target.value })} placeholder="Full-Stack Software Engineer (Java & React)" className="input" />
              </div>
              <div>
                <label className="label">Email</label>
                <input value={content.email} onChange={(e) => setContent({ ...content, email: e.target.value })} className="input" />
              </div>
              <div>
                <label className="label">Phone</label>
                <input value={content.phone} onChange={(e) => setContent({ ...content, phone: e.target.value })} className="input" />
              </div>
              <div>
                <label className="label">Location</label>
                <input value={content.location} onChange={(e) => setContent({ ...content, location: e.target.value })} placeholder="Bengaluru, India" className="input" />
              </div>
              <div>
                <label className="label">LinkedIn URL</label>
                <input value={content.linkedinUrl} onChange={(e) => setContent({ ...content, linkedinUrl: e.target.value })} placeholder="linkedin.com/in/..." className="input" />
              </div>
              <div>
                <label className="label">GitHub URL</label>
                <input value={content.githubUrl} onChange={(e) => setContent({ ...content, githubUrl: e.target.value })} placeholder="github.com/..." className="input" />
              </div>
              <div>
                <label className="label">Portfolio URL</label>
                <input value={content.portfolioUrl} onChange={(e) => setContent({ ...content, portfolioUrl: e.target.value })} className="input" />
              </div>
            </div>
          )}

          {step === 1 && (
            <div className="space-y-4">
              <div>
                <label className="label">Professional Summary</label>
                <textarea rows={4} value={content.summary} onChange={(e) => setContent({ ...content, summary: e.target.value })} className="input" placeholder="Results-driven engineer with X years building scalable..." />
              </div>
              <div>
                <label className="label">Skills (comma-separated)</label>
                <textarea rows={3} value={skillsInput} onChange={(e) => setSkillsInput(e.target.value)} className="input" placeholder="Java, Spring Boot, React, TypeScript, MySQL, Docker, AWS" />
              </div>
            </div>
          )}

          {step === 2 && (
            <div className="space-y-4">
              {content.experience.map((exp, idx) => (
                <div key={idx} className="space-y-2.5 rounded-xl border border-slate-200 bg-slate-50/50 p-3.5">
                  <div className="flex justify-between">
                    <span className="text-xs font-bold text-slate-500">Experience #{idx + 1}</span>
                    {content.experience.length > 1 && (
                      <button onClick={() => setContent({ ...content, experience: content.experience.filter((_, i) => i !== idx) })} className="text-xs text-rose-600">Remove</button>
                    )}
                  </div>
                  <div className="grid gap-2.5 sm:grid-cols-2">
                    <input placeholder="Role / Title" value={exp.role} onChange={(e) => { const arr = [...content.experience]; arr[idx] = { ...exp, role: e.target.value }; setContent({ ...content, experience: arr }); }} className="input" />
                    <input placeholder="Company" value={exp.company} onChange={(e) => { const arr = [...content.experience]; arr[idx] = { ...exp, company: e.target.value }; setContent({ ...content, experience: arr }); }} className="input" />
                    <input placeholder="Start (e.g. Jan 2023)" value={exp.startDate} onChange={(e) => { const arr = [...content.experience]; arr[idx] = { ...exp, startDate: e.target.value }; setContent({ ...content, experience: arr }); }} className="input" />
                    <input placeholder="End (or Present)" value={exp.endDate} onChange={(e) => { const arr = [...content.experience]; arr[idx] = { ...exp, endDate: e.target.value }; setContent({ ...content, experience: arr }); }} className="input" />
                  </div>
                  <textarea
                    rows={3}
                    placeholder="Achievement bullets (one per line)…"
                    value={exp.bullets.join('\n')}
                    onChange={(e) => { const arr = [...content.experience]; arr[idx] = { ...exp, bullets: e.target.value.split('\n') }; setContent({ ...content, experience: arr }); }}
                    className="input"
                  />
                </div>
              ))}
              <button onClick={() => setContent({ ...content, experience: [...content.experience, { role: '', company: '', location: '', startDate: '', endDate: '', current: false, bullets: [''] }] })} className="btn-secondary w-full !py-2">
                <Plus className="h-4 w-4" /> Add Experience
              </button>
            </div>
          )}

          {step === 3 && (
            <div className="space-y-4">
              {content.projects.map((proj, idx) => (
                <div key={idx} className="space-y-2.5 rounded-xl border border-slate-200 bg-slate-50/50 p-3.5">
                  <div className="flex justify-between">
                    <span className="text-xs font-bold text-slate-500">Project #{idx + 1}</span>
                    {content.projects.length > 1 && (
                      <button onClick={() => setContent({ ...content, projects: content.projects.filter((_, i) => i !== idx) })} className="text-xs text-rose-600">Remove</button>
                    )}
                  </div>
                  <input placeholder="Project Name" value={proj.name} onChange={(e) => { const arr = [...content.projects]; arr[idx] = { ...proj, name: e.target.value }; setContent({ ...content, projects: arr }); }} className="input" />
                  <input placeholder="Tech Stack (e.g. React, Spring Boot, MySQL)" value={proj.techStack} onChange={(e) => { const arr = [...content.projects]; arr[idx] = { ...proj, techStack: e.target.value }; setContent({ ...content, projects: arr }); }} className="input" />
                  <input placeholder="Live or GitHub Link" value={proj.link} onChange={(e) => { const arr = [...content.projects]; arr[idx] = { ...proj, link: e.target.value }; setContent({ ...content, projects: arr }); }} className="input" />
                  <textarea rows={2} placeholder="Impact bullets (one per line)…" value={proj.bullets.join('\n')} onChange={(e) => { const arr = [...content.projects]; arr[idx] = { ...proj, bullets: e.target.value.split('\n') }; setContent({ ...content, projects: arr }); }} className="input" />
                </div>
              ))}
              <button onClick={() => setContent({ ...content, projects: [...content.projects, { name: '', techStack: '', link: '', bullets: [''] }] })} className="btn-secondary w-full !py-2">
                <Plus className="h-4 w-4" /> Add Project
              </button>
            </div>
          )}

          {step === 4 && (
            <div className="space-y-4">
              {content.education.map((ed, idx) => (
                <div key={idx} className="grid gap-2.5 rounded-xl border border-slate-200 bg-slate-50/50 p-3.5 sm:grid-cols-2">
                  <input placeholder="Degree (e.g. B.Tech CS)" value={ed.degree} onChange={(e) => { const arr = [...content.education]; arr[idx] = { ...ed, degree: e.target.value }; setContent({ ...content, education: arr }); }} className="input" />
                  <input placeholder="Institution" value={ed.institution} onChange={(e) => { const arr = [...content.education]; arr[idx] = { ...ed, institution: e.target.value }; setContent({ ...content, education: arr }); }} className="input" />
                  <input placeholder="Graduation Year" value={ed.graduationYear} onChange={(e) => { const arr = [...content.education]; arr[idx] = { ...ed, graduationYear: e.target.value }; setContent({ ...content, education: arr }); }} className="input" />
                  <input placeholder="CGPA / Grade" value={ed.grade} onChange={(e) => { const arr = [...content.education]; arr[idx] = { ...ed, grade: e.target.value }; setContent({ ...content, education: arr }); }} className="input" />
                </div>
              ))}
              <div className="space-y-2 border-t border-slate-100 pt-3">
                <div className="flex items-center justify-between">
                  <span className="label !mb-0">Certifications</span>
                  <button onClick={() => setContent({ ...content, certifications: [...content.certifications, { name: '', issuer: '', year: '' }] })} className="text-xs font-bold text-brand-600">+ Add Cert</button>
                </div>
                {content.certifications.map((cert, idx) => (
                  <div key={idx} className="grid gap-2 sm:grid-cols-3">
                    <input placeholder="Cert Name" value={cert.name} onChange={(e) => { const arr = [...content.certifications]; arr[idx] = { ...cert, name: e.target.value }; setContent({ ...content, certifications: arr }); }} className="input" />
                    <input placeholder="Issuer" value={cert.issuer} onChange={(e) => { const arr = [...content.certifications]; arr[idx] = { ...cert, issuer: e.target.value }; setContent({ ...content, certifications: arr }); }} className="input" />
                    <input placeholder="Year" value={cert.year} onChange={(e) => { const arr = [...content.certifications]; arr[idx] = { ...cert, year: e.target.value }; setContent({ ...content, certifications: arr }); }} className="input" />
                  </div>
                ))}
              </div>
            </div>
          )}

          <div className="flex items-center justify-between border-t border-slate-100 pt-4">
            <button onClick={() => setStep(Math.max(0, step - 1))} disabled={step === 0} className="btn-secondary !py-2">Back</button>
            <div className="flex gap-2">
              {selectedId && (
                <button onClick={() => handleDownload(selectedId, title)} className="btn-secondary !py-2">
                  <Download className="h-4 w-4" /> PDF
                </button>
              )}
              {step < STEPS.length - 1 ? (
                <button onClick={() => setStep(step + 1)} className="btn-primary !py-2">Next Step</button>
              ) : (
                <button onClick={handleSave} disabled={saving} className="btn-primary !py-2">
                  <Sparkles className="h-4 w-4" /> Save Final
                </button>
              )}
            </div>
          </div>
        </div>

        {/* Live Desktop Preview */}
        <div className="hidden lg:block lg:col-span-6">
          <div className="sticky top-20">
            <ResumePreview content={previewContent} isPro={user?.isPro} />
          </div>
        </div>
      </div>

      {/* Mobile Live Preview Drawer */}
      {previewOpen && (
        <div className="fixed inset-0 z-50 flex flex-col bg-slate-900/60 backdrop-blur-sm lg:hidden">
          <div className="mt-10 flex flex-1 flex-col overflow-hidden rounded-t-3xl bg-slate-100">
            <div className="flex items-center justify-between border-b border-slate-200 bg-white px-5 py-3.5">
              <h3 className="font-bold text-slate-900">Live ATS Preview</h3>
              <button onClick={() => setPreviewOpen(false)} className="rounded-lg p-1.5 text-slate-500 hover:bg-slate-100">
                <X className="h-5 w-5" />
              </button>
            </div>
            <div className="flex-1 overflow-y-auto p-4">
              <ResumePreview content={previewContent} isPro={user?.isPro} />
            </div>
          </div>
        </div>
      )}
    </div>
  );
};
