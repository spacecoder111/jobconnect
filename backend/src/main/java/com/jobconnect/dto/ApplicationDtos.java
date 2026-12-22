package com.jobconnect.dto;

import com.jobconnect.entity.Enums.ApplicationStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public final class ApplicationDtos {
    private ApplicationDtos() {}

    public record ApplyRequest(
            @NotNull(message = "Please select a resume")
            Long resumeId,
            @Size(max = 6000)
            String coverLetter,
            Map<String, String> screeningAnswers
    ) {}

    public record UpdateApplicationStatusRequest(
            @NotNull ApplicationStatus status,
            @Size(max = 2000) String interviewDetails,
            @Size(max = 2000) String recruiterNotes
    ) {}

    public record ApplicationResponse(
            Long id,
            Long jobId,
            String jobTitle,
            String companyName,
            boolean companyVerified,
            String location,
            Long candidateId,
            String candidateName,
            String candidateEmail,
            String candidatePhone,
            String candidateHeadline,
            String candidateLocation,
            Integer candidateExperienceYears,
            boolean candidateIsPro,
            Long resumeId,
            String resumeTitle,
            String coverLetter,
            Map<String, String> screeningAnswers,
            int atsScore,
            List<String> matchedKeywords,
            List<String> missingKeywords,
            ApplicationStatus status,
            String interviewDetails,
            String recruiterNotes,
            Instant appliedAt,
            Instant updatedAt
    ) {}

    public record RecruiterDashboardStats(
            long totalJobs,
            long activeJobs,
            long totalApplications,
            long shortlistedCount,
            long interviewCount,
            long offeredCount,
            boolean companyVerified
    ) {}
}
