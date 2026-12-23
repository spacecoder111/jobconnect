export type Role = 'CANDIDATE' | 'RECRUITER' | 'ADMIN';
export type PlanType = 'FREE' | 'PRO_MONTHLY' | 'PRO_PASS_90D';
export type WorkMode = 'REMOTE' | 'HYBRID' | 'ONSITE';
export type JobType = 'FULL_TIME' | 'PART_TIME' | 'CONTRACT' | 'INTERNSHIP';
export type JobStatus = 'DRAFT' | 'PENDING_REVIEW' | 'ACTIVE' | 'PAUSED' | 'CLOSED' | 'REJECTED';
export type ApplicationStatus = 'APPLIED' | 'SHORTLISTED' | 'INTERVIEW' | 'OFFERED' | 'REJECTED';
export type PaymentStatus = 'CREATED' | 'CAPTURED' | 'FAILED';
export type ResumeSourceType = 'BUILT' | 'UPLOADED';

export interface ApiResponse<T> {
  success: boolean;
  message: string;
  data: T;
  timestamp: string;
}

export interface Company {
  id: number;
  recruiterId: number;
  recruiterName: string;
  recruiterEmail: string;
  name: string;
  website?: string;
  industry?: string;
  companySize?: string;
  location?: string;
  description?: string;
  verified: boolean;
  createdAt: string;
}

export interface User {
  id: number;
  fullName: string;
  email: string;
  authProvider: 'LOCAL' | 'GOOGLE';
  role: Role;
  emailVerified: boolean;
  planType: PlanType;
  effectivePlan: PlanType;
  isPro: boolean;
  planExpiresAt?: string;
  monthlyAtsScansUsed: number;
  monthlyAtsScansLimit: number;
  atsResetDate: string;
  phone?: string;
  location?: string;
  headline?: string;
  bio?: string;
  experienceYears?: number;
  skillsCsv?: string;
  linkedinUrl?: string;
  githubUrl?: string;
  portfolioUrl?: string;
  avatarUrl?: string;
  company?: Company | null;
  createdAt: string;
}

export interface AuthResponse {
  accessToken: string;
  expiresInSeconds: number;
  user: User;
}

export interface Job {
  id: number;
  companyId?: number | null;
  companyName: string;
  companyIndustry?: string;
  companySize?: string;
  companyWebsite?: string;
  companyLocation?: string;
  companyDescription?: string;
  companyVerified: boolean;
  source: string;
  externalUrl?: string | null;
  external: boolean;
  title: string;
  slug: string;
  description: string;
  requirements?: string;
  skills: string[];
  screeningQuestions: string[];
  location: string;
  workMode: WorkMode;
  jobType: JobType;
  minSalary?: number;
  maxSalary?: number;
  currency: string;
  experienceMin: number;
  experienceMax?: number;
  status: JobStatus;
  deadline?: string;
  viewsCount: number;
  applicationCount: number;
  saved: boolean;
  applied: boolean;
  createdAt: string;
}

export interface PagedResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  last: boolean;
}

export interface ExperienceItem {
  role: string;
  company: string;
  location: string;
  startDate: string;
  endDate: string;
  current: boolean;
  bullets: string[];
}

export interface ProjectItem {
  name: string;
  techStack: string;
  link: string;
  bullets: string[];
}

export interface EducationItem {
  degree: string;
  institution: string;
  location: string;
  graduationYear: string;
  grade: string;
}

export interface CertificationItem {
  name: string;
  issuer: string;
  year: string;
}

export interface ResumeContent {
  fullName: string;
  email: string;
  phone: string;
  location: string;
  headline: string;
  linkedinUrl: string;
  githubUrl: string;
  portfolioUrl: string;
  summary: string;
  skills: string[];
  experience: ExperienceItem[];
  projects: ProjectItem[];
  education: EducationItem[];
  certifications: CertificationItem[];
}

export interface Resume {
  id: number;
  title: string;
  sourceType: ResumeSourceType;
  content?: ResumeContent | null;
  originalFilename?: string;
  extractedTextPreview: string;
  primary: boolean;
  hasFile: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface AtsSuggestion {
  category: string;
  severity: 'HIGH' | 'MEDIUM' | 'LOW';
  title: string;
  detail: string;
}

export interface AtsScan {
  id: number;
  jobId?: number;
  jobTitle?: string;
  resumeFilename: string;
  overallScore: number;
  keywordScore: number;
  formattingScore: number;
  quantificationScore: number;
  sectionScore: number;
  matchedKeywords: string[];
  missingKeywords: string[];
  suggestions: AtsSuggestion[];
  remainingFreeScans: number;
  createdAt: string;
}

export interface Application {
  id: number;
  jobId: number;
  jobTitle: string;
  companyName: string;
  companyVerified: boolean;
  location: string;
  candidateId: number;
  candidateName: string;
  candidateEmail: string;
  candidatePhone?: string;
  candidateHeadline?: string;
  candidateLocation?: string;
  candidateExperienceYears?: number;
  candidateIsPro: boolean;
  resumeId: number;
  resumeTitle: string;
  coverLetter?: string;
  screeningAnswers: Record<string, string>;
  atsScore: number;
  matchedKeywords: string[];
  missingKeywords: string[];
  status: ApplicationStatus;
  interviewDetails?: string;
  recruiterNotes?: string;
  appliedAt: string;
  updatedAt: string;
}

export interface RecruiterStats {
  totalJobs: number;
  activeJobs: number;
  totalApplications: number;
  shortlistedCount: number;
  interviewCount: number;
  offeredCount: number;
  companyVerified: boolean;
}

export interface PlanInfo {
  code: PlanType;
  name: string;
  amountPaise: number;
  priceInr: number;
  durationDays: number;
  billingLabel: string;
  features: string[];
  popular: boolean;
}

export interface CreateOrderResponse {
  orderId: string;
  amountPaise: number;
  currency: string;
  razorpayKeyId: string;
  planCode: PlanType;
  planName: string;
  receiptNumber: string;
  userName: string;
  userEmail: string;
  userPhone?: string;
}

export interface Payment {
  id: number;
  planCode: PlanType;
  razorpayOrderId: string;
  razorpayPaymentId?: string;
  amountPaise: number;
  amountInr: number;
  currency: string;
  status: PaymentStatus;
  receiptNumber: string;
  failureReason?: string;
  createdAt: string;
  paidAt?: string;
}

export interface AdminStats {
  totalUsers: number;
  totalCandidates: number;
  totalRecruiters: number;
  proSubscribers: number;
  totalJobs: number;
  activeJobs: number;
  pendingCompanies: number;
  totalApplications: number;
  capturedPayments: number;
  totalRevenuePaise: number;
}
