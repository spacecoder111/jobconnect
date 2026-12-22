package com.jobconnect.dto;

import com.jobconnect.entity.Enums.JobStatus;
import jakarta.validation.constraints.NotNull;

public final class AdminDtos {
    private AdminDtos() {}

    public record AdminStatsResponse(
            long totalUsers,
            long totalCandidates,
            long totalRecruiters,
            long proSubscribers,
            long totalJobs,
            long activeJobs,
            long pendingCompanies,
            long totalApplications,
            long capturedPayments,
            long totalRevenuePaise
    ) {}

    public record VerifyCompanyRequest(
            @NotNull Boolean verified
    ) {}

    public record ModerateJobRequest(
            @NotNull JobStatus status
    ) {}
}
