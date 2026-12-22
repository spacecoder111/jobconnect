import React from 'react';
import { NavLink } from 'react-router-dom';
import {
  Briefcase,
  Sparkles,
  FileText,
  BookmarkCheck,
  UserCircle2,
  LayoutDashboard,
  PlusCircle,
  Building2,
  ShieldCheck,
} from 'lucide-react';
import { useAuth } from '../context/AuthContext';

export const MobileBottomNav: React.FC = () => {
  const { user } = useAuth();

  const items =
    user?.role === 'RECRUITER'
      ? [
          { to: '/recruiter', label: 'Home', icon: LayoutDashboard, end: true },
          { to: '/recruiter/post-job', label: 'Post', icon: PlusCircle },
          { to: '/recruiter/jobs', label: 'Jobs', icon: Building2 },
          { to: '/billing', label: 'Plans', icon: Sparkles },
          { to: '/profile', label: 'Account', icon: UserCircle2 },
        ]
      : user?.role === 'ADMIN'
      ? [
          { to: '/admin', label: 'Admin', icon: ShieldCheck, end: true },
          { to: '/jobs', label: 'Jobs', icon: Briefcase },
          { to: '/recruiter', label: 'Recruiter', icon: LayoutDashboard },
          { to: '/billing', label: 'Plans', icon: Sparkles },
          { to: '/profile', label: 'Account', icon: UserCircle2 },
        ]
      : [
          { to: '/jobs', label: 'Jobs', icon: Briefcase },
          { to: '/ats-scanner', label: 'ATS Scan', icon: Sparkles },
          { to: '/resume-builder', label: 'Resume', icon: FileText },
          { to: '/applications', label: 'Applied', icon: BookmarkCheck },
          { to: user ? '/profile' : '/login', label: 'Account', icon: UserCircle2 },
        ];

  return (
    <nav className="safe-pb fixed bottom-0 left-0 right-0 z-40 border-t border-slate-200 bg-white/95 backdrop-blur-md md:hidden">
      <div className="mx-auto grid max-w-lg grid-cols-5">
        {items.map(({ to, label, icon: Icon, end }) => (
          <NavLink
            key={to}
            to={to}
            end={end}
            className={({ isActive }) =>
              `flex flex-col items-center justify-center gap-0.5 py-2 text-[11px] font-semibold transition ${
                isActive ? 'text-brand-600' : 'text-slate-500 hover:text-slate-800'
              }`
            }
          >
            <Icon className="h-5 w-5" />
            <span>{label}</span>
          </NavLink>
        ))}
      </div>
    </nav>
  );
};
