import { api } from './client';
import type {
  AdminStats,
  ApiResponse,
  Application,
  ApplicationStatus,
  AtsScan,
  AuthResponse,
  Company,
  CreateOrderResponse,
  Job,
  JobStatus,
  JobType,
  PagedResponse,
  Payment,
  PlanInfo,
  PlanType,
  RecruiterStats,
  Resume,
  ResumeContent,
  Role,
  User,
  WorkMode,
} from '../types';

export const authApi = {
  register: (payload: {
    fullName: string;
    email: string;
    password: string;
    phone?: string;
    role: Role;
    companyName?: string;
  }) => api.post<ApiResponse<void>>('/api/auth/register', payload),
  verifyEmail: (email: string, otp: string) =>
    api.post<ApiResponse<AuthResponse>>('/api/auth/verify-email', { email, otp }),
  resendOtp: (email: string) => api.post<ApiResponse<void>>('/api/auth/resend-otp', { email }),
  login: (email: string, password: string) =>
    api.post<ApiResponse<AuthResponse>>('/api/auth/login', { email, password }),
  exchangeOAuthCode: (code: string) =>
    api.post<ApiResponse<AuthResponse>>('/api/auth/oauth/exchange', { code }),
  refresh: () => api.post<ApiResponse<AuthResponse>>('/api/auth/refresh', {}),
  logout: () => api.post<ApiResponse<void>>('/api/auth/logout', {}),
  forgotPassword: (email: string) => api.post<ApiResponse<void>>('/api/auth/forgot-password', { email }),
  resetPassword: (token: string, newPassword: string) =>
    api.post<ApiResponse<void>>('/api/auth/reset-password', { token, newPassword }),
  oauthStatus: () => api.get<ApiResponse<{ googleEnabled: boolean }>>('/api/auth/oauth-status'),
};

export const userApi = {
  me: () => api.get<ApiResponse<User>>('/api/users/me'),
  updateProfile: (payload: Partial<User> & { fullName: string }) =>
    api.put<ApiResponse<User>>('/api/users/me', payload),
  changePassword: (currentPassword: string, newPassword: string) =>
    api.post<ApiResponse<void>>('/api/users/change-password', { currentPassword, newPassword }),
  uploadAvatar: (file: File) => {
    const fd = new FormData();
    fd.append('file', file);
    return api.post<ApiResponse<User>>('/api/users/me/avatar', fd, {
      headers: { 'Content-Type': 'multipart/form-data' },
    });
  },
  upsertCompany: (payload: {
    name: string;
    website?: string;
    industry?: string;
    companySize?: string;
    location?: string;
    description?: string;
  }) => api.put<ApiResponse<Company>>('/api/users/me/company', payload),
};

export interface JobSearchParams {
  keyword?: string;
  location?: string;
  workMode?: WorkMode | '';
  jobType?: JobType | '';
  minSalary?: number;
  maxExperience?: number;
  skill?: string;
  postedWithinDays?: number;
  source?: string;
  page?: number;
  size?: number;
}

export const jobApi = {
  search: (params: JobSearchParams) => {
    const clean: Record<string, string | number> = {};
    Object.entries(params).forEach(([k, v]) => {
      if (v !== undefined && v !== '' && v !== null) clean[k] = v;
    });
    return api.get<ApiResponse<PagedResponse<Job>>>('/api/jobs', { params: clean });
  },
  syncStatus: () => api.get<ApiResponse<{ lastSyncedAt?: string | null; sources: string[] }>>('/api/jobs/sync-status'),
  getById: (id: number) => api.get<ApiResponse<Job>>(`/api/jobs/${id}`),
  saved: () => api.get<ApiResponse<Job[]>>('/api/jobs/saved'),
  toggleSave: (id: number) => api.post<ApiResponse<{ saved: boolean }>>(`/api/jobs/${id}/save`),
  create: (payload: Record<string, unknown>) => api.post<ApiResponse<Job>>('/api/jobs', payload),
  update: (id: number, payload: Record<string, unknown>) => api.put<ApiResponse<Job>>(`/api/jobs/${id}`, payload),
  delete: (id: number) => api.delete<ApiResponse<void>>(`/api/jobs/${id}`),
};

export const applicationApi = {
  apply: (
    jobId: number,
    payload: { resumeId: number; coverLetter?: string; screeningAnswers?: Record<string, string> }
  ) => api.post<ApiResponse<Application>>(`/api/jobs/${jobId}/apply`, payload),
  myApplications: () => api.get<ApiResponse<Application[]>>('/api/applications/me'),
  recruiterStats: () => api.get<ApiResponse<RecruiterStats>>('/api/recruiter/stats'),
  recruiterJobs: () => api.get<ApiResponse<Job[]>>('/api/recruiter/jobs'),
  jobApplicants: (jobId: number) => api.get<ApiResponse<Application[]>>(`/api/recruiter/jobs/${jobId}/applicants`),
  updateStatus: (
    applicationId: number,
    payload: { status: ApplicationStatus; interviewDetails?: string; recruiterNotes?: string }
  ) => api.patch<ApiResponse<Application>>(`/api/recruiter/applications/${applicationId}/status`, payload),
};

export const resumeApi = {
  list: () => api.get<ApiResponse<Resume[]>>('/api/resumes'),
  get: (id: number) => api.get<ApiResponse<Resume>>(`/api/resumes/${id}`),
  create: (payload: { title: string; content: ResumeContent; primary: boolean }) =>
    api.post<ApiResponse<Resume>>('/api/resumes', payload),
  update: (id: number, payload: { title: string; content: ResumeContent; primary: boolean }) =>
    api.put<ApiResponse<Resume>>(`/api/resumes/${id}`, payload),
  upload: (file: File, title: string, primary = false) => {
    const fd = new FormData();
    fd.append('file', file);
    if (title) fd.append('title', title);
    fd.append('primary', String(primary));
    return api.post<ApiResponse<Resume>>('/api/resumes/upload', fd, {
      headers: { 'Content-Type': 'multipart/form-data' },
    });
  },
  download: (id: number) => api.get<Blob>(`/api/resumes/${id}/download`, { responseType: 'blob' }),
  delete: (id: number) => api.delete<ApiResponse<void>>(`/api/resumes/${id}`),
};

export const atsApi = {
  aiStatus: () => api.get<ApiResponse<{ configured: boolean }>>('/api/ats/ai-status'),
  scan: (payload: { file?: File; resumeId?: number; jobId?: number; jobDescription?: string }) => {
    const fd = new FormData();
    if (payload.file) fd.append('file', payload.file);
    if (payload.resumeId) fd.append('resumeId', String(payload.resumeId));
    if (payload.jobId) fd.append('jobId', String(payload.jobId));
    if (payload.jobDescription) fd.append('jobDescription', payload.jobDescription);
    return api.post<ApiResponse<AtsScan>>('/api/ats/scan', fd, {
      headers: { 'Content-Type': 'multipart/form-data' },
    });
  },
  history: () => api.get<ApiResponse<AtsScan[]>>('/api/ats/scans'),
  rewriteBullets: (payload: { bulletText: string; targetRole?: string; jobDescription?: string }) =>
    api.post<ApiResponse<{ provider: string; content: string }>>('/api/ats/rewrite-bullets', payload),
  coverLetter: (payload: {
    jobId?: number;
    resumeId?: number;
    jobTitle?: string;
    companyName?: string;
    jobDescription?: string;
    resumeHighlights?: string;
    tone?: string;
  }) => api.post<ApiResponse<{ provider: string; content: string }>>('/api/ats/cover-letter', payload),
  interviewQuestions: (payload: { jobId?: number; jobTitle?: string; jobDescription?: string }) =>
    api.post<ApiResponse<{ provider: string; content: string }>>('/api/ats/interview-questions', payload),
};

export const paymentApi = {
  plans: () => api.get<ApiResponse<PlanInfo[]>>('/api/payments/plans'),
  createOrder: (planCode: PlanType) =>
    api.post<ApiResponse<CreateOrderResponse>>('/api/payments/create-order', { planCode }),
  verify: (payload: { razorpayOrderId: string; razorpayPaymentId: string; razorpaySignature: string }) =>
    api.post<ApiResponse<Payment>>('/api/payments/verify', payload),
  history: () => api.get<ApiResponse<Payment[]>>('/api/payments/history'),
  downloadInvoice: (paymentId: number) =>
    api.get<Blob>(`/api/payments/${paymentId}/invoice`, { responseType: 'blob' }),
};

export const adminApi = {
  stats: () => api.get<ApiResponse<AdminStats>>('/api/admin/stats'),
  companies: () => api.get<ApiResponse<Company[]>>('/api/admin/companies'),
  verifyCompany: (companyId: number, verified: boolean) =>
    api.patch<ApiResponse<Company>>(`/api/admin/companies/${companyId}/verify`, { verified }),
  jobs: () => api.get<ApiResponse<Job[]>>('/api/admin/jobs'),
  syncJobs: () =>
    api.post<ApiResponse<{ added: number; updated: number; pruned: number; totalLiveExternal: number; syncedAt: string; sources: string[] }>>('/api/admin/jobs/sync'),
  moderateJob: (jobId: number, status: JobStatus) =>
    api.patch<ApiResponse<Job>>(`/api/admin/jobs/${jobId}/moderate`, { status }),
};
