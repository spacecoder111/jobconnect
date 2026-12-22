import React, { useState } from 'react';
import { Loader2, Save, Lock, Building2, Crown, Camera } from 'lucide-react';
import { Link } from 'react-router-dom';
import { userApi } from '../../api/services';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { extractErrorMessage } from '../../utils/format';

export const ProfileSettingsPage: React.FC = () => {
  const { user, refreshUser } = useAuth();
  const { success, error } = useToast();

  const [form, setForm] = useState({
    fullName: user?.fullName || '',
    phone: user?.phone || '',
    location: user?.location || '',
    headline: user?.headline || '',
    bio: user?.bio || '',
    experienceYears: user?.experienceYears ?? 0,
    skillsCsv: user?.skillsCsv || '',
    linkedinUrl: user?.linkedinUrl || '',
    githubUrl: user?.githubUrl || '',
    portfolioUrl: user?.portfolioUrl || '',
  });
  const [saving, setSaving] = useState(false);

  const [companyForm, setCompanyForm] = useState({
    name: user?.company?.name || '',
    website: user?.company?.website || '',
    industry: user?.company?.industry || '',
    companySize: user?.company?.companySize || '',
    location: user?.company?.location || '',
    description: user?.company?.description || '',
  });
  const [savingCompany, setSavingCompany] = useState(false);

  const [currentPassword, setCurrentPassword] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [changingPwd, setChangingPwd] = useState(false);

  const handleSaveProfile = async (e: React.FormEvent) => {
    e.preventDefault();
    setSaving(true);
    try {
      await userApi.updateProfile({ ...form, experienceYears: Number(form.experienceYears) });
      await refreshUser();
      success('Profile saved!');
    } catch (err) {
      error(extractErrorMessage(err));
    } finally {
      setSaving(false);
    }
  };

  const handleSaveCompany = async (e: React.FormEvent) => {
    e.preventDefault();
    setSavingCompany(true);
    try {
      await userApi.upsertCompany(companyForm);
      await refreshUser();
      success('Company details saved!');
    } catch (err) {
      error(extractErrorMessage(err));
    } finally {
      setSavingCompany(false);
    }
  };

  const handleChangePassword = async (e: React.FormEvent) => {
    e.preventDefault();
    setChangingPwd(true);
    try {
      await userApi.changePassword(currentPassword, newPassword);
      setCurrentPassword('');
      setNewPassword('');
      success('Password updated! Other sessions have been signed out.');
    } catch (err) {
      error(extractErrorMessage(err));
    } finally {
      setChangingPwd(false);
    }
  };

  const handleAvatar = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    try {
      await userApi.uploadAvatar(file);
      await refreshUser();
      success('Avatar uploaded!');
    } catch (err) {
      error(extractErrorMessage(err));
    }
  };

  return (
    <div className="mx-auto max-w-4xl space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-extrabold tracking-tight text-slate-900">Account Settings</h1>
          <p className="text-sm text-slate-500">{user?.email} • Role: {user?.role}</p>
        </div>
        <div className="flex items-center gap-2">
          <label className="btn-secondary cursor-pointer !py-2">
            <Camera className="h-4 w-4" /> Avatar
            <input type="file" accept="image/jpeg,image/png,image/webp" className="hidden" onChange={handleAvatar} />
          </label>
          <Link to="/billing" className="btn-primary !py-2">
            <Crown className="h-4 w-4" /> {user?.isPro ? 'Pro Active' : 'Upgrade Plan'}
          </Link>
        </div>
      </div>

      <form onSubmit={handleSaveProfile} className="card space-y-4 p-5 sm:p-6">
        <h2 className="text-base font-bold text-slate-900">Personal &amp; Career Profile</h2>
        <div className="grid gap-4 sm:grid-cols-2">
          <div><label className="label">Full Name</label><input className="input" value={form.fullName} onChange={(e) => setForm({ ...form, fullName: e.target.value })} required /></div>
          <div><label className="label">Phone</label><input className="input" value={form.phone} onChange={(e) => setForm({ ...form, phone: e.target.value })} /></div>
          <div><label className="label">Location</label><input className="input" value={form.location} onChange={(e) => setForm({ ...form, location: e.target.value })} placeholder="Bengaluru, India" /></div>
          <div><label className="label">Experience (years)</label><input type="number" min={0} max={50} className="input" value={form.experienceYears} onChange={(e) => setForm({ ...form, experienceYears: Number(e.target.value) })} /></div>
          <div className="sm:col-span-2"><label className="label">Headline</label><input className="input" value={form.headline} onChange={(e) => setForm({ ...form, headline: e.target.value })} /></div>
          <div className="sm:col-span-2"><label className="label">Skills (comma-separated)</label><input className="input" value={form.skillsCsv} onChange={(e) => setForm({ ...form, skillsCsv: e.target.value })} /></div>
          <div><label className="label">LinkedIn</label><input className="input" value={form.linkedinUrl} onChange={(e) => setForm({ ...form, linkedinUrl: e.target.value })} /></div>
          <div><label className="label">GitHub</label><input className="input" value={form.githubUrl} onChange={(e) => setForm({ ...form, githubUrl: e.target.value })} /></div>
          <div className="sm:col-span-2"><label className="label">Bio / Summary</label><textarea rows={3} className="input" value={form.bio} onChange={(e) => setForm({ ...form, bio: e.target.value })} /></div>
        </div>
        <button type="submit" disabled={saving} className="btn-primary">
          {saving ? <Loader2 className="h-4 w-4 animate-spin" /> : <Save className="h-4 w-4" />} Save Profile
        </button>
      </form>

      {(user?.role === 'RECRUITER' || user?.role === 'ADMIN') && (
        <form onSubmit={handleSaveCompany} className="card space-y-4 p-5 sm:p-6">
          <h2 className="flex items-center gap-2 text-base font-bold text-slate-900">
            <Building2 className="h-4 w-4 text-brand-600" /> Company Profile
            {user.company?.verified && <span className="rounded-full bg-emerald-50 px-2 py-0.5 text-[11px] font-bold text-emerald-700">Verified</span>}
          </h2>
          <div className="grid gap-4 sm:grid-cols-2">
            <div><label className="label">Company Name</label><input className="input" value={companyForm.name} onChange={(e) => setCompanyForm({ ...companyForm, name: e.target.value })} required /></div>
            <div><label className="label">Website</label><input className="input" value={companyForm.website} onChange={(e) => setCompanyForm({ ...companyForm, website: e.target.value })} /></div>
            <div><label className="label">Industry</label><input className="input" value={companyForm.industry} onChange={(e) => setCompanyForm({ ...companyForm, industry: e.target.value })} /></div>
            <div><label className="label">Company Size</label><input className="input" value={companyForm.companySize} onChange={(e) => setCompanyForm({ ...companyForm, companySize: e.target.value })} placeholder="51-200" /></div>
            <div className="sm:col-span-2"><label className="label">Location</label><input className="input" value={companyForm.location} onChange={(e) => setCompanyForm({ ...companyForm, location: e.target.value })} /></div>
            <div className="sm:col-span-2"><label className="label">Description</label><textarea rows={3} className="input" value={companyForm.description} onChange={(e) => setCompanyForm({ ...companyForm, description: e.target.value })} /></div>
          </div>
          <button type="submit" disabled={savingCompany} className="btn-primary">
            {savingCompany ? <Loader2 className="h-4 w-4 animate-spin" /> : <Save className="h-4 w-4" />} Save Company
          </button>
        </form>
      )}

      <form onSubmit={handleChangePassword} className="card space-y-4 p-5 sm:p-6">
        <h2 className="flex items-center gap-2 text-base font-bold text-slate-900">
          <Lock className="h-4 w-4 text-slate-500" /> Change Password
        </h2>
        <div className="grid gap-4 sm:grid-cols-2">
          <div><label className="label">Current Password</label><input type="password" className="input" value={currentPassword} onChange={(e) => setCurrentPassword(e.target.value)} required /></div>
          <div><label className="label">New Password</label><input type="password" className="input" value={newPassword} onChange={(e) => setNewPassword(e.target.value)} placeholder="Min 8 chars, Aa1@" required /></div>
        </div>
        <button type="submit" disabled={changingPwd} className="btn-secondary">
          {changingPwd && <Loader2 className="h-4 w-4 animate-spin" />} Update Password
        </button>
      </form>
    </div>
  );
};
