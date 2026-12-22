package com.jobconnect.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

public final class AtsDtos {
    private AtsDtos() {}

    public record AtsSuggestion(
            String category,
            String severity,
            String title,
            String detail
    ) {}

    public record AtsAnalysisResult(
            int overallScore,
            int keywordScore,
            int formattingScore,
            int quantificationScore,
            int sectionScore,
            List<String> matchedKeywords,
            List<String> missingKeywords,
            List<AtsSuggestion> suggestions
    ) {}

    public record AtsScanResponse(
            Long id,
            Long jobId,
            String jobTitle,
            String resumeFilename,
            int overallScore,
            int keywordScore,
            int formattingScore,
            int quantificationScore,
            int sectionScore,
            List<String> matchedKeywords,
            List<String> missingKeywords,
            List<AtsSuggestion> suggestions,
            int remainingFreeScans,
            Instant createdAt
    ) {}

    public record RewriteBulletsRequest(
            @NotBlank @Size(max = 3000) String bulletText,
            @Size(max = 200) String targetRole,
            @Size(max = 5000) String jobDescription
    ) {}

    public record CoverLetterRequest(
            Long jobId,
            Long resumeId,
            @Size(max = 200) String jobTitle,
            @Size(max = 180) String companyName,
            @Size(max = 8000) String jobDescription,
            @Size(max = 5000) String resumeHighlights,
            @Size(max = 40) String tone
    ) {}

    public record InterviewQuestionsRequest(
            Long jobId,
            @Size(max = 200) String jobTitle,
            @Size(max = 6000) String jobDescription
    ) {}

    public record AiTextResponse(
            String provider,
            String content
    ) {}
}
