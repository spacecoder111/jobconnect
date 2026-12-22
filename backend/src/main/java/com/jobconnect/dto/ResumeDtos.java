package com.jobconnect.dto;

import com.jobconnect.entity.Enums.ResumeSourceType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

public final class ResumeDtos {
    private ResumeDtos() {}

    public record ExperienceItem(
            String role,
            String company,
            String location,
            String startDate,
            String endDate,
            boolean current,
            List<String> bullets
    ) {}

    public record ProjectItem(
            String name,
            String techStack,
            String link,
            List<String> bullets
    ) {}

    public record EducationItem(
            String degree,
            String institution,
            String location,
            String graduationYear,
            String grade
    ) {}

    public record CertificationItem(
            String name,
            String issuer,
            String year
    ) {}

    public record ResumeContent(
            String fullName,
            String email,
            String phone,
            String location,
            String headline,
            String linkedinUrl,
            String githubUrl,
            String portfolioUrl,
            String summary,
            List<String> skills,
            List<ExperienceItem> experience,
            List<ProjectItem> projects,
            List<EducationItem> education,
            List<CertificationItem> certifications
    ) {}

    public record SaveResumeRequest(
            @NotBlank @Size(min = 2, max = 180) String title,
            @Valid ResumeContent content,
            boolean primary
    ) {}

    public record ResumeResponse(
            Long id,
            String title,
            ResumeSourceType sourceType,
            ResumeContent content,
            String originalFilename,
            String extractedTextPreview,
            boolean primary,
            boolean hasFile,
            Instant createdAt,
            Instant updatedAt
    ) {}
}
