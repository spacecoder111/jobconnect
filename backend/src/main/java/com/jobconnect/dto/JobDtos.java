package com.jobconnect.dto;

import com.jobconnect.entity.Enums.JobStatus;
import com.jobconnect.entity.Enums.JobType;
import com.jobconnect.entity.Enums.WorkMode;
import jakarta.validation.constraints.*;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class JobDtos {
    private JobDtos() {}

    public record JobRequest(
            @NotBlank @Size(min = 3, max = 200) String title,
            @NotBlank @Size(min = 30, max = 15000) String description,
            @Size(max = 8000) String requirements,
            @NotBlank @Size(max = 1000) String skillsRequired,
            List<String> screeningQuestions,
            @NotBlank @Size(max = 150) String location,
            @NotNull WorkMode workMode,
            @NotNull JobType jobType,
            @Min(0) Integer minSalary,
            @Min(0) Integer maxSalary,
            @Size(max = 10) String currency,
            @Min(0) @Max(40) int experienceMin,
            @Min(0) @Max(50) Integer experienceMax,
            JobStatus status,
            LocalDate deadline
    ) {}

    public record JobResponse(
            Long id,
            Long companyId,
            String companyName,
            String companyIndustry,
            String companySize,
            String companyWebsite,
            String companyLocation,
            String companyDescription,
            boolean companyVerified,
            String source,
            String externalUrl,
            boolean external,
            String title,
            String slug,
            String description,
            String requirements,
            List<String> skills,
            List<String> screeningQuestions,
            String location,
            WorkMode workMode,
            JobType jobType,
            Integer minSalary,
            Integer maxSalary,
            String currency,
            int experienceMin,
            Integer experienceMax,
            JobStatus status,
            LocalDate deadline,
            long viewsCount,
            long applicationCount,
            boolean saved,
            boolean applied,
            Instant createdAt
    ) {}

    public record PagedResponse<T>(
            List<T> content,
            int page,
            int size,
            long totalElements,
            int totalPages,
            boolean last
    ) {}
}
