import React from 'react';
import { Navbar } from './Navbar';
import { MobileBottomNav } from './MobileBottomNav';

export const Layout: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  return (
    <div className="flex min-h-screen flex-col bg-slate-50">
      <Navbar />
      <main className="mx-auto w-full max-w-7xl flex-1 px-4 pt-5 pb-24 sm:px-6 md:pb-12">{children}</main>
      <footer className="hidden border-t border-slate-200 bg-white py-6 text-center text-xs text-slate-500 md:block">
        © {new Date().getFullYear()} JobConnect — Career SaaS, ATS Optimizer &amp; Hiring Platform. Secured with JWT Rotation, BCrypt-12 &amp; Razorpay HMAC verification.
      </footer>
      <MobileBottomNav />
    </div>
  );
};
