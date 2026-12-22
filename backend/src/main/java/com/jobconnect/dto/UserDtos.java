package com.jobconnect.dto;

import com.jobconnect.entity.Enums.AuthProvider;
import com.jobconnect.entity.Enums.PlanType;
import com.jobconnect.entity.Enums.Role;
import jakarta.validation.constraints.*;

import java.time.Instant;
import java.time.LocalDate;

public final class UserDtos {
    private UserDtos() {}

    public record UserResponse(
            Long id,
            String fullName,
            String email,
            AuthProvider authProvider,
            Role role,
            boolean emailVerified,
            PlanType planType,
            PlanType effectivePlan,
            boolean isPro,
            Instant planExpiresAt,
            int monthlyAtsScansUsed,
            int monthlyAtsScansLimit,
            LocalDate atsResetDate,
            String phone,
            String location,
            String headline,
            String bio,
            Integer experienceYears,
            String skillsCsv,
            String linkedinUrl,
            String githubUrl,
            String portfolioUrl,
            String avatarUrl,
            CompanyResponse company,
            Instant createdAt
    ) {}

    public record UpdateProfileRequest(
            @NotBlank @Size(min = 2, max = 120) String fullName,
            @Size(max = 30) String phone,
            @Size(max = 150) String location,
            @Size(max = 200) String headline,
            @Size(max = 2000) String bio,
            @Min(0) @Max(60) Integer experienceYears,
            @Size(max = 1500) String skillsCsv,
            @Size(max = 255) String linkedinUrl,
            @Size(max = 255) String githubUrl,
            @Size(max = 255) String portfolioUrl
    ) {}

    public record ChangePasswordRequest(
            @NotBlank String currentPassword,
            @NotBlank
            @Pattern(
                    regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z\\d]).{8,72}$",
                    message = "Password must be 8+ chars with uppercase, lowercase, digit, and special character"
            )
            String newPassword
    ) {}

    public record CompanyRequest(
            @NotBlank @Size(min = 2, max = 180) String name,
            @Size(max = 255) String website,
            @Size(max = 120) String industry,
            @Size(max = 60) String companySize,
            @Size(max = 150) String location,
            @Size(max = 3000) String description
    ) {}

    public record CompanyResponse(
            Long id,
            Long recruiterId,
            String recruiterName,
            String recruiterEmail,
            String name,
            String website,
            String industry,
            String companySize,
            String location,
            String description,
            boolean verified,
            Instant createdAt
    ) {}
}
