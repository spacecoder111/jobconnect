import React from 'react';
import type { ResumeContent } from '../types';

export const ResumePreview: React.FC<{ content: ResumeContent; isPro?: boolean }> = ({ content, isPro }) => {
  const contactParts = [
    content.email,
    content.phone,
    content.location,
    content.linkedinUrl,
    content.githubUrl,
    content.portfolioUrl,
  ].filter(Boolean);

  return (
    <div className="rounded-xl border border-slate-200 bg-white p-6 text-slate-900 shadow-sm sm:p-8">
      <div className="border-b border-slate-200 pb-3">
        <h2 className="text-xl font-extrabold tracking-tight text-slate-900">
          {content.fullName || 'Your Full Name'}
        </h2>
        {content.headline && <p className="mt-0.5 text-sm font-medium text-brand-600">{content.headline}</p>}
        {contactParts.length > 0 && (
          <p className="mt-1.5 text-[11px] leading-relaxed text-slate-500">{contactParts.join('  •  ')}</p>
        )}
      </div>

      {content.summary && (
        <div className="mt-4">
          <h3 className="text-[11px] font-bold uppercase tracking-wider text-slate-800 border-b border-slate-200 pb-0.5">
            Professional Summary
          </h3>
          <p className="mt-1.5 text-xs leading-relaxed text-slate-700 whitespace-pre-line">{content.summary}</p>
        </div>
      )}

      {content.skills.filter(Boolean).length > 0 && (
        <div className="mt-4">
          <h3 className="text-[11px] font-bold uppercase tracking-wider text-slate-800 border-b border-slate-200 pb-0.5">
            Technical Skills
          </h3>
          <p className="mt-1.5 text-xs leading-relaxed text-slate-700">
            {content.skills.filter(Boolean).join(', ')}
          </p>
        </div>
      )}

      {content.experience.some((e) => e.role || e.company) && (
        <div className="mt-4">
          <h3 className="text-[11px] font-bold uppercase tracking-wider text-slate-800 border-b border-slate-200 pb-0.5">
            Experience
          </h3>
          <div className="mt-2 space-y-3">
            {content.experience
              .filter((e) => e.role || e.company)
              .map((exp, idx) => (
                <div key={idx}>
                  <div className="flex flex-wrap items-baseline justify-between gap-1">
                    <p className="text-xs font-bold text-slate-900">
                      {exp.role}
                      {exp.company ? ` — ${exp.company}` : ''}
                    </p>
                    <p className="text-[10.5px] italic text-slate-500">
                      {[exp.startDate, exp.current ? 'Present' : exp.endDate].filter(Boolean).join(' – ')}
                    </p>
                  </div>
                  {exp.location && <p className="text-[10.5px] text-slate-500">{exp.location}</p>}
                  <ul className="mt-1 list-disc space-y-0.5 pl-4 text-xs leading-relaxed text-slate-700">
                    {exp.bullets.filter(Boolean).map((b, bi) => (
                      <li key={bi}>{b}</li>
                    ))}
                  </ul>
                </div>
              ))}
          </div>
        </div>
      )}

      {content.projects.some((p) => p.name) && (
        <div className="mt-4">
          <h3 className="text-[11px] font-bold uppercase tracking-wider text-slate-800 border-b border-slate-200 pb-0.5">
            Projects
          </h3>
          <div className="mt-2 space-y-2.5">
            {content.projects
              .filter((p) => p.name)
              .map((proj, idx) => (
                <div key={idx}>
                  <p className="text-xs font-bold text-slate-900">
                    {proj.name}
                    {proj.techStack && <span className="font-normal text-slate-500"> ({proj.techStack})</span>}
                  </p>
                  {proj.link && <p className="text-[10.5px] text-brand-600">{proj.link}</p>}
                  <ul className="mt-1 list-disc space-y-0.5 pl-4 text-xs text-slate-700">
                    {proj.bullets.filter(Boolean).map((b, bi) => (
                      <li key={bi}>{b}</li>
                    ))}
                  </ul>
                </div>
              ))}
          </div>
        </div>
      )}

      {content.education.some((ed) => ed.degree || ed.institution) && (
        <div className="mt-4">
          <h3 className="text-[11px] font-bold uppercase tracking-wider text-slate-800 border-b border-slate-200 pb-0.5">
            Education
          </h3>
          <div className="mt-2 space-y-1.5">
            {content.education
              .filter((ed) => ed.degree || ed.institution)
              .map((ed, idx) => (
                <div key={idx} className="flex flex-wrap items-baseline justify-between gap-1 text-xs">
                  <div>
                    <span className="font-bold text-slate-900">{ed.degree}</span>
                    {ed.institution && <span className="text-slate-700"> — {ed.institution}</span>}
                    {ed.grade && <span className="ml-1 text-[11px] text-slate-500">({ed.grade})</span>}
                  </div>
                  <span className="text-[11px] italic text-slate-500">{ed.graduationYear}</span>
                </div>
              ))}
          </div>
        </div>
      )}

      {content.certifications.some((c) => c.name) && (
        <div className="mt-4">
          <h3 className="text-[11px] font-bold uppercase tracking-wider text-slate-800 border-b border-slate-200 pb-0.5">
            Certifications
          </h3>
          <ul className="mt-1.5 space-y-0.5 text-xs text-slate-700">
            {content.certifications
              .filter((c) => c.name)
              .map((cert, idx) => (
                <li key={idx}>
                  • <span className="font-medium">{cert.name}</span>
                  {cert.issuer && ` — ${cert.issuer}`}
                  {cert.year && ` (${cert.year})`}
                </li>
              ))}
          </ul>
        </div>
      )}

      {!isPro && (
        <p className="mt-6 text-center text-[10px] italic text-slate-400">
          Built with JobConnect Free Plan — Upgrade to Pro for watermark-free exports
        </p>
      )}
    </div>
  );
};
