package com.jobconnect.entity;

public final class Enums {

    private Enums() {}

    public enum Role {
        CANDIDATE,
        RECRUITER,
        ADMIN
    }

    public enum AuthProvider {
        LOCAL,
        GOOGLE
    }

    public enum PlanType {
        FREE(0, 0),
        PRO_MONTHLY(14900, 30),
        PRO_PASS_90D(29900, 90);

        private final int amountPaise;
        private final int durationDays;

        PlanType(int amountPaise, int durationDays) {
            this.amountPaise = amountPaise;
            this.durationDays = durationDays;
        }

        public int getAmountPaise() {
            return amountPaise;
        }

        public int getDurationDays() {
            return durationDays;
        }

        public boolean isPro() {
            return this != FREE;
        }
    }

    public enum TokenType {
        EMAIL_OTP,
        PASSWORD_RESET,
        OAUTH_EXCHANGE
    }

    public enum WorkMode {
        REMOTE,
        HYBRID,
        ONSITE
    }

    public enum JobType {
        FULL_TIME,
        PART_TIME,
        CONTRACT,
        INTERNSHIP
    }

    public enum JobStatus {
        DRAFT,
        PENDING_REVIEW,
        ACTIVE,
        PAUSED,
        CLOSED,
        REJECTED
    }

    public enum ResumeSourceType {
        BUILT,
        UPLOADED
    }

    public enum ApplicationStatus {
        APPLIED,
        SHORTLISTED,
        INTERVIEW,
        OFFERED,
        REJECTED
    }

    public enum PaymentStatus {
        CREATED,
        CAPTURED,
        FAILED
    }
}
