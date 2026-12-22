import React from 'react';
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { AuthProvider } from './context/AuthContext';
import { ToastProvider } from './context/ToastContext';
import { Layout } from './components/Layout';
import { ProtectedRoute } from './components/ProtectedRoute';

import { HomePage } from './pages/HomePage';
import { LoginPage } from './pages/auth/LoginPage';
import { SignUpPage } from './pages/auth/SignUpPage';
import { VerifyOtpPage } from './pages/auth/VerifyOtpPage';
import { ForgotPasswordPage } from './pages/auth/ForgotPasswordPage';
import { ResetPasswordPage } from './pages/auth/ResetPasswordPage';
import { OAuthCallbackPage } from './pages/auth/OAuthCallbackPage';

import { JobFeedPage } from './pages/candidate/JobFeedPage';
import { JobDetailsPage } from './pages/candidate/JobDetailsPage';
import { AtsScannerPage } from './pages/candidate/AtsScannerPage';
import { ResumeBuilderPage } from './pages/candidate/ResumeBuilderPage';
import { MyApplicationsPage } from './pages/candidate/MyApplicationsPage';
import { CoverLetterPage } from './pages/candidate/CoverLetterPage';
import { ProfileSettingsPage } from './pages/candidate/ProfileSettingsPage';

import { RecruiterDashboardPage } from './pages/recruiter/RecruiterDashboardPage';
import { PostJobPage } from './pages/recruiter/PostJobPage';
import { ManageJobsPage } from './pages/recruiter/ManageJobsPage';
import { ApplicantPipelinePage } from './pages/recruiter/ApplicantPipelinePage';

import { BillingPage } from './pages/billing/BillingPage';
import { AdminDashboardPage } from './pages/admin/AdminDashboardPage';

export function App() {
  return (
    <BrowserRouter>
      <ToastProvider>
        <AuthProvider>
          <Layout>
            <Routes>
              {/* Public */}
              <Route path="/" element={<HomePage />} />
              <Route path="/login" element={<LoginPage />} />
              <Route path="/signup" element={<SignUpPage />} />
              <Route path="/verify-otp" element={<VerifyOtpPage />} />
              <Route path="/forgot-password" element={<ForgotPasswordPage />} />
              <Route path="/reset-password" element={<ResetPasswordPage />} />
              <Route path="/oauth/callback" element={<OAuthCallbackPage />} />
              <Route path="/jobs" element={<JobFeedPage />} />
              <Route path="/jobs/:id" element={<JobDetailsPage />} />
              <Route path="/billing" element={<BillingPage />} />

              {/* Authenticated Candidate / General */}
              <Route path="/ats-scanner" element={<ProtectedRoute><AtsScannerPage /></ProtectedRoute>} />
              <Route path="/resume-builder" element={<ProtectedRoute><ResumeBuilderPage /></ProtectedRoute>} />
              <Route path="/cover-letter" element={<ProtectedRoute><CoverLetterPage /></ProtectedRoute>} />
              <Route path="/applications" element={<ProtectedRoute><MyApplicationsPage /></ProtectedRoute>} />
              <Route path="/profile" element={<ProtectedRoute><ProfileSettingsPage /></ProtectedRoute>} />

              {/* Recruiter */}
              <Route path="/recruiter" element={<ProtectedRoute roles={['RECRUITER', 'ADMIN']}><RecruiterDashboardPage /></ProtectedRoute>} />
              <Route path="/recruiter/post-job" element={<ProtectedRoute roles={['RECRUITER', 'ADMIN']}><PostJobPage /></ProtectedRoute>} />
              <Route path="/recruiter/jobs" element={<ProtectedRoute roles={['RECRUITER', 'ADMIN']}><ManageJobsPage /></ProtectedRoute>} />
              <Route path="/recruiter/jobs/:id/applicants" element={<ProtectedRoute roles={['RECRUITER', 'ADMIN']}><ApplicantPipelinePage /></ProtectedRoute>} />

              {/* Admin */}
              <Route path="/admin" element={<ProtectedRoute roles={['ADMIN']}><AdminDashboardPage /></ProtectedRoute>} />

              <Route path="*" element={<Navigate to="/" replace />} />
            </Routes>
          </Layout>
        </AuthProvider>
      </ToastProvider>
    </BrowserRouter>
  );
}

export default App;
