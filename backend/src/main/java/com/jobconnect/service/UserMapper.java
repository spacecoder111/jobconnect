package com.jobconnect.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jobconnect.config.AppProperties;
import com.jobconnect.dto.ApplicationDtos.ApplicationResponse;
import com.jobconnect.dto.JobDtos.JobResponse;
import com.jobconnect.dto.PaymentDtos.PaymentResponse;
import com.jobconnect.dto.UserDtos.CompanyResponse;
import com.jobconnect.dto.UserDtos.UserResponse;
import com.jobconnect.entity.*;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

@Component
public class UserMapper {

    private final ObjectMapper objectMapper;
    private final AppProperties props;

    public UserMapper(ObjectMapper objectMapper, AppProperties props) {
        this.objectMapper = objectMapper;
        this.props = props;
    }

    public UserResponse toUserResponse(User u, Company company) {
        u.resetMonthlyAtsIfDue();
        boolean pro = u.isActivePro();
        int atsLimit = pro ? -1 : props.limits().freeMonthlyAtsScans();
        String avatarUrl = u.getAvatarPath() != null && !u.getAvatarPath().isBlank()
                ? "/api/users/me/avatar" : null;
        return new UserResponse(
                u.getId(),
                u.getFullName(),
                u.getEmail(),
                u.getAuthProvider(),
                u.getRole(),
                u.isEmailVerified(),
                u.getPlanType(),
                u.getEffectivePlan(),
                pro,
                u.getPlanExpiresAt(),
                u.getMonthlyAtsScansUsed(),
                atsLimit,
                u.getAtsResetDate(),
                u.getPhone(),
                u.getLocation(),
                u.getHeadline(),
                u.getBio(),
                u.getExperienceYears(),
                u.getSkillsCsv(),
                u.getLinkedinUrl(),
                u.getGithubUrl(),
                u.getPortfolioUrl(),
                avatarUrl,
                company == null ? null : toCompanyResponse(company),
                u.getCreatedAt()
        );
    }

    public CompanyResponse toCompanyResponse(Company c) {
        return new CompanyResponse(
                c.getId(),
                c.getRecruiter().getId(),
                c.getRecruiter().getFullName(),
                c.getRecruiter().getEmail(),
                c.getName(),
                c.getWebsite(),
                c.getIndustry(),
                c.getCompanySize(),
                c.getLocation(),
                c.getDescription(),
                c.isVerified(),
                c.getCreatedAt()
        );
    }

    public JobResponse toJobResponse(Job j, long appCount, boolean saved, boolean applied) {
        Company c = j.getCompany();
        String source = j.getSource() == null || j.getSource().isBlank() ? "DIRECT" : j.getSource();
        boolean isExternal = j.isExternal();
        return new JobResponse(
                j.getId(),
                c == null ? null : c.getId(),
                c != null ? c.getName() : (j.getExternalCompanyName() != null ? j.getExternalCompanyName() : "Global Employer"),
                c == null ? null : c.getIndustry(),
                c == null ? null : c.getCompanySize(),
                c != null ? c.getWebsite() : j.getExternalUrl(),
                c != null ? c.getLocation() : j.getLocation(),
                c == null ? null : c.getDescription(),
                c != null && c.isVerified(),
                source,
                j.getExternalUrl(),
                isExternal,
                j.getTitle(),
                j.getSlug(),
                j.getDescription(),
                j.getRequirements(),
                splitCsv(j.getSkillsRequired()),
                parseStringList(j.getScreeningQuestionsJson()),
                j.getLocation(),
                j.getWorkMode(),
                j.getJobType(),
                j.getMinSalary(),
                j.getMaxSalary(),
                j.getCurrency(),
                j.getExperienceMin(),
                j.getExperienceMax(),
                j.getStatus(),
                j.getDeadline(),
                j.getViewsCount(),
                appCount,
                saved,
                applied,
                j.getPublishedAt() != null ? j.getPublishedAt() : j.getCreatedAt()
        );
    }

    public ApplicationResponse toApplicationResponse(Application a) {
        Job j = a.getJob();
        User cand = a.getCandidate();
        String companyName = j.getCompany() != null ? j.getCompany().getName()
                : (j.getExternalCompanyName() != null ? j.getExternalCompanyName() : "Global Employer");
        boolean verified = j.getCompany() != null && j.getCompany().isVerified();
        return new ApplicationResponse(
                a.getId(),
                j.getId(),
                j.getTitle(),
                companyName,
                verified,
                j.getLocation(),
                cand.getId(),
                cand.getFullName(),
                cand.getEmail(),
                cand.getPhone(),
                cand.getHeadline(),
                cand.getLocation(),
                cand.getExperienceYears(),
                cand.isActivePro(),
                a.getResume().getId(),
                a.getResume().getTitle(),
                a.getCoverLetter(),
                parseStringMap(a.getScreeningAnswersJson()),
                a.getAtsScore(),
                splitCsv(a.getMatchedKeywords()),
                splitCsv(a.getMissingKeywords()),
                a.getStatus(),
                a.getInterviewDetails(),
                a.getRecruiterNotes(),
                a.getAppliedAt(),
                a.getUpdatedAt()
        );
    }

    public PaymentResponse toPaymentResponse(Payment p) {
        return new PaymentResponse(
                p.getId(),
                p.getPlanCode(),
                p.getRazorpayOrderId(),
                p.getRazorpayPaymentId(),
                p.getAmountPaise(),
                p.getAmountPaise() / 100,
                p.getCurrency(),
                p.getStatus(),
                p.getReceiptNumber(),
                p.getFailureReason(),
                p.getCreatedAt(),
                p.getPaidAt()
        );
    }

    public List<String> splitCsv(String csv) {
        if (csv == null || csv.isBlank()) return List.of();
        return Arrays.stream(csv.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
    }

    public List<String> parseStringList(String json) {
        if (json == null || json.isBlank()) return List.of();
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    public Map<String, String> parseStringMap(String json) {
        if (json == null || json.isBlank()) return Map.of();
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception e) {
            return Collections.emptyMap();
        }
    }

    public String toJson(Object obj) {
        if (obj == null) return null;
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (Exception e) {
            return null;
        }
    }
}
