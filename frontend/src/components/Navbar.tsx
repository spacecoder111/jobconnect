import React from 'react';
import { Link, NavLink, useNavigate } from 'react-router-dom';
import {
  Briefcase,
  Sparkles,
  FileText,
  BookmarkCheck,
  Crown,
  LogOut,
  UserCircle2,
  LayoutDashboard,
  ShieldCheck,
  Building2,
  PlusCircle,
  Wand2,
} from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';

export const Navbar: React.FC = () => {
  const { user, logout } = useAuth();
  const { success } = useToast();
  const navigate = useNavigate();

  const handleLogout = async () => {
    await logout();
    success('Signed out safely');
    navigate('/login');
  };

  const navClass = ({ isActive }: { isActive: boolean }) =>
    `inline-flex items-center gap-1.5 rounded-lg px-3 py-2 text-sm font-medium transition ${
      isActive ? 'bg-brand-50 text-brand-700' : 'text-slate-600 hover:bg-slate-100 hover:text-slate-900'
    }`;

  return (
    <header className="sticky top-0 z-40 border-b border-slate-200/80 bg-white/90 backdrop-blur-md">
      <div className="mx-auto flex h-16 max-w-7xl items-center justify-between px-4 sm:px-6">
        <Link to="/" className="flex items-center gap-2 font-extrabold tracking-tight text-slate-900">
          <div className="flex h-9 w-9 items-center justify-center rounded-xl bg-gradient-to-br from-brand-600 to-indigo-600 text-white shadow-sm">
            <Briefcase className="h-5 w-5" />
          </div>
          <span className="text-lg">
            Job<span className="text-brand-600">Connect</span>
          </span>
        </Link>

        <nav className="hidden items-center gap-1 md:flex">
          <NavLink to="/jobs" className={navClass}>
            <Briefcase className="h-4 w-4" /> Jobs
          </NavLink>

          {(!user || user.role === 'CANDIDATE') && (
            <>
              <NavLink to="/ats-scanner" className={navClass}>
                <Sparkles className="h-4 w-4" /> ATS Scan
              </NavLink>
              <NavLink to="/resume-builder" className={navClass}>
                <FileText className="h-4 w-4" /> Resume
              </NavLink>
              <NavLink to="/cover-letter" className={navClass}>
                <Wand2 className="h-4 w-4" /> AI Studio
              </NavLink>
              <NavLink to="/applications" className={navClass}>
                <BookmarkCheck className="h-4 w-4" /> Applied
              </NavLink>
            </>
          )}

          {user?.role === 'RECRUITER' && (
            <>
              <NavLink to="/recruiter" end className={navClass}>
                <LayoutDashboard className="h-4 w-4" /> Dashboard
              </NavLink>
              <NavLink to="/recruiter/post-job" className={navClass}>
                <PlusCircle className="h-4 w-4" /> Post Job
              </NavLink>
              <NavLink to="/recruiter/jobs" className={navClass}>
                <Building2 className="h-4 w-4" /> Manage Jobs
              </NavLink>
            </>
          )}

          {user?.role === 'ADMIN' && (
            <>
              <NavLink to="/admin" end className={navClass}>
                <ShieldCheck className="h-4 w-4" /> Admin
              </NavLink>
              <NavLink to="/recruiter" className={navClass}>
                <LayoutDashboard className="h-4 w-4" /> Recruiter
              </NavLink>
            </>
          )}

          <NavLink to="/billing" className={navClass}>
            <Crown className="h-4 w-4 text-amber-500" /> Pricing
          </NavLink>
        </nav>

        <div className="flex items-center gap-2">
          {user ? (
            <>
              {user.isPro && (
                <span className="hidden items-center gap-1 rounded-full border border-amber-200 bg-gradient-to-r from-amber-50 to-orange-50 px-2.5 py-1 text-xs font-bold text-amber-700 sm:inline-flex">
                  <Crown className="h-3.5 w-3.5 text-amber-500" /> PRO
                </span>
              )}
              <Link
                to="/profile"
                className="inline-flex items-center gap-2 rounded-xl border border-slate-200 bg-white px-2.5 py-1.5 text-sm font-medium text-slate-700 transition hover:bg-slate-50"
              >
                <UserCircle2 className="h-4 w-4 text-brand-600" />
                <span className="hidden max-w-[120px] truncate sm:inline">{user.fullName.split(' ')[0]}</span>
              </Link>
              <button
                onClick={handleLogout}
                title="Sign out"
                className="inline-flex h-9 w-9 items-center justify-center rounded-xl border border-slate-200 text-slate-500 transition hover:border-rose-200 hover:bg-rose-50 hover:text-rose-600"
              >
                <LogOut className="h-4 w-4" />
              </button>
            </>
          ) : (
            <>
              <Link to="/login" className="btn-secondary !py-2 !px-3.5">
                Log in
              </Link>
              <Link to="/signup" className="btn-primary !py-2 !px-3.5">
                Sign up
              </Link>
            </>
          )}
        </div>
      </div>
    </header>
  );
};
