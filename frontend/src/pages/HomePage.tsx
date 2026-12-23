import React from 'react';
import { Link } from 'react-router-dom';
import {
  Sparkles,
  FileText,
  Briefcase,
  ShieldCheck,
  CheckCircle2,
  ArrowRight,
  Crown,
  Zap,
} from 'lucide-react';
import { useAuth } from '../context/AuthContext';

export const HomePage: React.FC = () => {
  const { user } = useAuth();

  return (
    <div className="space-y-14 pb-6">
      {/* Hero */}
      <section className="relative overflow-hidden rounded-3xl bg-gradient-to-br from-slate-900 via-brand-900 to-indigo-900 px-6 py-12 text-white shadow-xl sm:px-10 sm:py-16">
        <div className="pointer-events-none absolute -top-24 -right-24 h-72 w-72 rounded-full bg-brand-500/25 blur-3xl" />
        <div className="pointer-events-none absolute -bottom-24 -left-16 h-64 w-64 rounded-full bg-indigo-500/25 blur-3xl" />

        <div className="relative mx-auto max-w-3xl text-center">
          <div className="mb-4 inline-flex items-center gap-1.5 rounded-full border border-white/15 bg-white/10 px-3.5 py-1 text-xs font-semibold text-blue-100 backdrop-blur-sm">
            <Zap className="h-3.5 w-3.5 text-amber-300" />
            Live Auto-Synced Jobs • Real ATS Scoring • OpenPDF Resumes
          </div>
          <h1 className="text-3xl font-extrabold tracking-tight sm:text-5xl sm:leading-[1.1]">
            Get hired faster with an{' '}
            <span className="bg-gradient-to-r from-sky-300 to-indigo-200 bg-clip-text text-transparent">
              ATS-optimized
            </span>{' '}
            resume &amp; live global jobs.
          </h1>
          <p className="mx-auto mt-4 max-w-2xl text-sm leading-relaxed text-blue-100/90 sm:text-base">
            JobConnect automatically syncs real openings from Remotive, Jobicy &amp; Arbeitnow every 6 hours — paired with
            deterministic TF-IDF resume scanning, AI cover letters, and direct recruiter pipelines.
          </p>
          <div className="mt-7 flex flex-col items-center justify-center gap-3 sm:flex-row">
            <Link to="/jobs" className="btn-primary w-full !bg-white !text-slate-900 hover:!bg-blue-50 sm:w-auto sm:!px-6 sm:!py-3">
              Browse Live Jobs <ArrowRight className="h-4 w-4" />
            </Link>
            <Link
              to={user ? '/ats-scanner' : '/signup'}
              className="inline-flex w-full items-center justify-center gap-2 rounded-xl border border-white/25 bg-white/10 px-6 py-3 text-sm font-semibold text-white backdrop-blur-sm transition hover:bg-white/20 sm:w-auto"
            >
              <Sparkles className="h-4 w-4 text-amber-300" />
              {user ? 'Scan My Resume' : 'Create Free Account'}
            </Link>
          </div>
        </div>
      </section>

      {/* Feature Grid */}
      <section>
        <div className="mb-6 text-center">
          <h2 className="text-2xl font-extrabold tracking-tight text-slate-900">Everything you need to land offers</h2>
          <p className="mt-1 text-sm text-slate-500">Built end-to-end with zero mock data or fake logic.</p>
        </div>
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
          {[
            {
              icon: Briefcase,
              title: 'Verified Job Feed',
              desc: 'Filter by skill, salary, remote mode, experience, and apply with screening questions in 30 seconds.',
              to: '/jobs',
              color: 'bg-blue-50 text-blue-600',
            },
            {
              icon: Sparkles,
              title: 'Real PDF ATS Scanner',
              desc: 'Upload any PDF resume parsed via Apache PDFBox. Get TF-IDF match score, missing keywords, and fixes.',
              to: '/ats-scanner',
              color: 'bg-indigo-50 text-indigo-600',
            },
            {
              icon: FileText,
              title: 'ATS Resume Builder',
              desc: 'Touch-friendly multi-step builder with live mobile preview and selectable-text OpenPDF downloads.',
              to: '/resume-builder',
              color: 'bg-emerald-50 text-emerald-600',
            },
            {
              icon: ShieldCheck,
              title: 'Recruiter ATS Pipeline',
              desc: 'Rank applicants automatically by ATS match score, inspect skills gaps, and email interview invites.',
              to: user?.role === 'RECRUITER' ? '/recruiter' : '/signup',
              color: 'bg-amber-50 text-amber-600',
            },
          ].map(({ icon: Icon, title, desc, to, color }) => (
            <Link key={title} to={to} className="card group p-5 transition hover:-translate-y-0.5 hover:border-brand-200 hover:shadow-md">
              <div className={`mb-3 flex h-11 w-11 items-center justify-center rounded-xl ${color}`}>
                <Icon className="h-5 w-5" />
              </div>
              <h3 className="font-bold text-slate-900 group-hover:text-brand-700">{title}</h3>
              <p className="mt-1.5 text-sm leading-relaxed text-slate-500">{desc}</p>
            </Link>
          ))}
        </div>
      </section>

      {/* Pro Teaser */}
      <section className="card flex flex-col items-start justify-between gap-6 border-brand-200 bg-gradient-to-r from-brand-50 via-white to-indigo-50 p-6 sm:flex-row sm:items-center sm:p-8">
        <div className="space-y-2">
          <div className="inline-flex items-center gap-1.5 text-xs font-bold uppercase tracking-wider text-brand-700">
            <Crown className="h-4 w-4 text-amber-500" /> JobConnect Pro
          </div>
          <h3 className="text-xl font-extrabold text-slate-900 sm:text-2xl">
            Stand out with a Verified Pro badge &amp; unlimited AI tools
          </h3>
          <div className="flex flex-wrap gap-x-4 gap-y-1 text-xs font-medium text-slate-600 sm:text-sm">
            <span className="inline-flex items-center gap-1"><CheckCircle2 className="h-4 w-4 text-emerald-500" /> Unlimited ATS Scans</span>
            <span className="inline-flex items-center gap-1"><CheckCircle2 className="h-4 w-4 text-emerald-500" /> AI Bullet &amp; Cover Letters</span>
            <span className="inline-flex items-center gap-1"><CheckCircle2 className="h-4 w-4 text-emerald-500" /> Watermark-free PDFs</span>
          </div>
        </div>
        <Link to="/billing" className="btn-primary w-full shrink-0 sm:w-auto sm:!px-6 sm:!py-3">
          View Plans — from ₹149
        </Link>
      </section>
    </div>
  );
};
