import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Loader2, Plus, Trash2 } from 'lucide-react';
import { jobApi } from '../../api/services';
import { useToast } from '../../context/ToastContext';
import { extractErrorMessage } from '../../utils/format';

export const PostJobPage: React.FC = () => {
  const { success, error } = useToast();
  const navigate = useNavigate();

  const [form, setForm] = useState({
    title: '',
    description: '',
    requirements: '',
    skillsRequired: '',
    location: '',
    workMode: 'HYBRID',
    jobType: 'FULL_TIME',
    minSalary: '',
    maxSalary: '',
    currency: 'INR',
    experienceMin: 0,
    experienceMax: 3,
    deadline: '',
  });
  const [questions, setQuestions] = useState<string[]>(['']);
  const [saving, setSaving] = useState(false);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setSaving(true);
    try {
      await jobApi.create({
        ...form,
        minSalary: form.minSalary ? Number(form.minSalary) : undefined,
        maxSalary: form.maxSalary ? Number(form.maxSalary) : undefined,
        experienceMin: Number(form.experienceMin),
        experienceMax: Number(form.experienceMax),
        deadline: form.deadline || undefined,
        screeningQuestions: questions.map((q) => q.trim()).filter(Boolean),
        status: 'ACTIVE',
      });
      success('Job posted live!');
      navigate('/recruiter/jobs');
    } catch (err) {
      error(extractErrorMessage(err));
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="mx-auto max-w-3xl space-y-5">
      <div>
        <h1 className="text-2xl font-extrabold tracking-tight text-slate-900">Post a New Job</h1>
        <p className="text-sm text-slate-500">Every applicant will be automatically scored and ranked by ATS compatibility.</p>
      </div>

      <form onSubmit={handleSubmit} className="card space-y-4 p-5 sm:p-7">
        <div>
          <label className="label">Job Title</label>
          <input className="input" required value={form.title} onChange={(e) => setForm({ ...form, title: e.target.value })} placeholder="e.g. Senior Java Backend Engineer" />
        </div>

        <div className="grid gap-4 sm:grid-cols-3">
          <div>
            <label className="label">Location</label>
            <input className="input" required value={form.location} onChange={(e) => setForm({ ...form, location: e.target.value })} placeholder="Bengaluru / Remote" />
          </div>
          <div>
            <label className="label">Work Mode</label>
            <select className="input" value={form.workMode} onChange={(e) => setForm({ ...form, workMode: e.target.value })}>
              <option value="REMOTE">Remote</option>
              <option value="HYBRID">Hybrid</option>
              <option value="ONSITE">On-site</option>
            </select>
          </div>
          <div>
            <label className="label">Job Type</label>
            <select className="input" value={form.jobType} onChange={(e) => setForm({ ...form, jobType: e.target.value })}>
              <option value="FULL_TIME">Full Time</option>
              <option value="INTERNSHIP">Internship</option>
              <option value="CONTRACT">Contract</option>
              <option value="PART_TIME">Part Time</option>
            </select>
          </div>
        </div>

        <div className="grid gap-4 sm:grid-cols-4">
          <div><label className="label">Min Salary (INR/yr)</label><input type="number" min={0} className="input" value={form.minSalary} onChange={(e) => setForm({ ...form, minSalary: e.target.value })} placeholder="1200000" /></div>
          <div><label className="label">Max Salary (INR/yr)</label><input type="number" min={0} className="input" value={form.maxSalary} onChange={(e) => setForm({ ...form, maxSalary: e.target.value })} placeholder="2400000" /></div>
          <div><label className="label">Exp Min (yrs)</label><input type="number" min={0} className="input" value={form.experienceMin} onChange={(e) => setForm({ ...form, experienceMin: Number(e.target.value) })} /></div>
          <div><label className="label">Exp Max (yrs)</label><input type="number" min={0} className="input" value={form.experienceMax} onChange={(e) => setForm({ ...form, experienceMax: Number(e.target.value) })} /></div>
        </div>

        <div>
          <label className="label">Required Skills (comma-separated)</label>
          <input className="input" required value={form.skillsRequired} onChange={(e) => setForm({ ...form, skillsRequired: e.target.value })} placeholder="Java, Spring Boot, MySQL, React, Docker, AWS" />
        </div>

        <div>
          <label className="label">Job Description</label>
          <textarea rows={5} className="input" required minLength={30} value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} placeholder="Describe responsibilities, impact, and team culture…" />
        </div>

        <div>
          <label className="label">Requirements</label>
          <textarea rows={3} className="input" value={form.requirements} onChange={(e) => setForm({ ...form, requirements: e.target.value })} placeholder="Must-have qualifications and nice-to-haves…" />
        </div>

        <div className="space-y-2">
          <div className="flex items-center justify-between">
            <label className="label !mb-0">Custom Screening Questions</label>
            <button type="button" onClick={() => setQuestions([...questions, ''])} className="inline-flex items-center gap-1 text-xs font-bold text-brand-600">
              <Plus className="h-3.5 w-3.5" /> Add Question
            </button>
          </div>
          {questions.map((q, idx) => (
            <div key={idx} className="flex gap-2">
              <input
                className="input"
                value={q}
                onChange={(e) => { const arr = [...questions]; arr[idx] = e.target.value; setQuestions(arr); }}
                placeholder={`Question ${idx + 1} (e.g. What is your notice period?)`}
              />
              {questions.length > 1 && (
                <button type="button" onClick={() => setQuestions(questions.filter((_, i) => i !== idx))} className="rounded-xl border border-slate-200 px-3 text-slate-400 hover:text-rose-600">
                  <Trash2 className="h-4 w-4" />
                </button>
              )}
            </div>
          ))}
        </div>

        <div>
          <label className="label">Application Deadline (optional)</label>
          <input type="date" className="input sm:w-56" value={form.deadline} onChange={(e) => setForm({ ...form, deadline: e.target.value })} />
        </div>

        <button type="submit" disabled={saving} className="btn-primary w-full !py-3">
          {saving && <Loader2 className="h-4 w-4 animate-spin" />}
          {saving ? 'Publishing…' : 'Publish Job Live'}
        </button>
      </form>
    </div>
  );
};
