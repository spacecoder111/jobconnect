package com.jobconnect.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jobconnect.config.AppProperties;
import com.jobconnect.dto.AtsDtos.*;
import com.jobconnect.entity.AtsScan;
import com.jobconnect.entity.Job;
import com.jobconnect.entity.Resume;
import com.jobconnect.entity.User;
import com.jobconnect.exception.ApiException;
import com.jobconnect.repository.AtsScanRepository;
import com.jobconnect.repository.JobRepository;
import com.jobconnect.repository.ResumeRepository;
import com.jobconnect.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@Service
public class AtsService {

    private final AtsEngineService atsEngineService;
    private final LlmService llmService;
    private final PdfService pdfService;
    private final UserRepository userRepository;
    private final JobRepository jobRepository;
    private final ResumeRepository resumeRepository;
    private final AtsScanRepository atsScanRepository;
    private final UserMapper userMapper;
    private final ObjectMapper objectMapper;
    private final AppProperties props;

    public AtsService(
            AtsEngineService atsEngineService,
            LlmService llmService,
            PdfService pdfService,
            UserRepository userRepository,
            JobRepository jobRepository,
            ResumeRepository resumeRepository,
            AtsScanRepository atsScanRepository,
            UserMapper userMapper,
            ObjectMapper objectMapper,
            AppProperties props
    ) {
        this.atsEngineService = atsEngineService;
        this.llmService = llmService;
        this.pdfService = pdfService;
        this.userRepository = userRepository;
        this.jobRepository = jobRepository;
        this.resumeRepository = resumeRepository;
        this.atsScanRepository = atsScanRepository;
        this.userMapper = userMapper;
        this.objectMapper = objectMapper;
        this.props = props;
    }

    @Transactional
    public AtsScanResponse scanResume(
            Long userId,
            MultipartFile file,
            Long resumeId,
            Long jobId,
            String jobDescription
    ) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> ApiException.notFound("User not found"));
        user.resetMonthlyAtsIfDue();

        if (!user.isActivePro() && user.getMonthlyAtsScansUsed() >= props.limits().freeMonthlyAtsScans()) {
            throw ApiException.paymentRequired(
                    "You've used all " + props.limits().freeMonthlyAtsScans() +
                    " free ATS scans this month. Upgrade to JobConnect Pro for unlimited scans!"
            );
        }

        // Resolve resume text
        String resumeText;
        String filename;
        Resume savedResume = null;
        if (file != null && !file.isEmpty()) {
            if (file.getSize() > 5L * 1024L * 1024L) {
                throw ApiException.badRequest("PDF must be 5 MB or smaller");
            }
            try {
                resumeText = pdfService.extractTextFromPdf(file.getBytes());
            } catch (IOException e) {
                throw ApiException.badRequest("Failed to read PDF file");
            }
            filename = file.getOriginalFilename() == null ? "uploaded-resume.pdf" : file.getOriginalFilename();
        } else if (resumeId != null) {
            savedResume = resumeRepository.findByIdAndUserId(resumeId, userId)
                    .orElseThrow(() -> ApiException.notFound("Selected resume not found"));
            resumeText = savedResume.getExtractedText() == null ? "" : savedResume.getExtractedText();
            filename = savedResume.getTitle() + ".pdf";
        } else {
            throw ApiException.badRequest("Please upload a PDF resume or select one of your saved resumes");
        }

        // Resolve job description
        Job job = null;
        String targetJd;
        if (jobId != null) {
            job = jobRepository.findById(jobId)
                    .orElseThrow(() -> ApiException.notFound("Selected job not found"));
            targetJd = job.getTitle() + "\n" + job.getSkillsRequired() + "\n" + job.getDescription()
                    + (job.getRequirements() == null ? "" : "\n" + job.getRequirements());
        } else if (jobDescription != null && jobDescription.trim().length() >= 30) {
            targetJd = jobDescription.trim();
        } else {
            throw ApiException.badRequest("Please select a job or paste a job description (at least 30 characters)");
        }

        AtsAnalysisResult analysis = atsEngineService.analyze(resumeText, targetJd);

        // Charge 1 free credit if not Pro
        if (!user.isActivePro()) {
            user.setMonthlyAtsScansUsed(user.getMonthlyAtsScansUsed() + 1);
            userRepository.save(user);
        }

        AtsScan scan = new AtsScan();
        scan.setUser(user);
        scan.setJob(job);
        scan.setResume(savedResume);
        scan.setResumeFilename(filename.length() > 250 ? filename.substring(0, 250) : filename);
        scan.setOverallScore(analysis.overallScore());
        scan.setKeywordScore(analysis.keywordScore());
        scan.setFormattingScore(analysis.formattingScore());
        scan.setQuantificationScore(analysis.quantificationScore());
        scan.setSectionScore(analysis.sectionScore());
        scan.setMatchedKeywords(String.join(",", analysis.matchedKeywords()));
        scan.setMissingKeywords(String.join(",", analysis.missingKeywords()));
        scan.setSuggestionsJson(userMapper.toJson(analysis.suggestions()));
        scan = atsScanRepository.save(scan);

        return toResponse(scan, user);
    }

    @Transactional(readOnly = true)
    public List<AtsScanResponse> getMyScans(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> ApiException.notFound("User not found"));
        return atsScanRepository.findTop20ByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(s -> toResponse(s, user))
                .toList();
    }

    public AiTextResponse rewriteBullets(Long userId, RewriteBulletsRequest req) {
        requirePro(userId, "AI Resume Bullet Rewriting");
        String systemPrompt = """
                You are an expert technical recruiter and ATS resume writer.
                Rewrite the user's resume bullet points to be concise, achievement-oriented, ATS-friendly, and quantified (using realistic placeholder brackets like [X%] only when metrics are absent).
                Start each bullet with a strong action verb. Output ONLY the improved bullet points as a clean markdown bullet list.
                """;
        String userPrompt = "Target Role: " + safe(req.targetRole(), "Software Engineer")
                + "\nOriginal Bullets:\n" + req.bulletText()
                + (req.jobDescription() != null && !req.jobDescription().isBlank()
                ? "\n\nTarget Job Description:\n" + req.jobDescription() : "");
        return llmService.generate(systemPrompt, userPrompt);
    }

    public AiTextResponse generateCoverLetter(Long userId, CoverLetterRequest req) {
        requirePro(userId, "AI Cover Letter Generator");
        String jobTitle = safe(req.jobTitle(), "the open position");
        String companyName = safe(req.companyName(), "your company");
        String jd = safe(req.jobDescription(), "");
        if (req.jobId() != null) {
            Job job = jobRepository.findById(req.jobId()).orElse(null);
            if (job != null) {
                jobTitle = job.getTitle();
                companyName = job.getCompany().getName();
                jd = job.getDescription() + "\nSkills: " + job.getSkillsRequired();
            }
        }
        String resumeText = safe(req.resumeHighlights(), "");
        if (req.resumeId() != null) {
            Resume r = resumeRepository.findByIdAndUserId(req.resumeId(), userId).orElse(null);
            if (r != null && r.getExtractedText() != null) {
                resumeText = r.getExtractedText().substring(0, Math.min(3500, r.getExtractedText().length()));
            }
        }

        String systemPrompt = """
                You are a career coach who writes crisp, genuine, tailored cover letters (250-350 words).
                Avoid clichés and fluff. Reference concrete skills matching the job description. Use a %s tone.
                """.formatted(safe(req.tone(), "confident and professional"));
        String userPrompt = "Role: " + jobTitle + "\nCompany: " + companyName
                + "\n\nJob Description:\n" + jd
                + "\n\nCandidate Background / Resume:\n" + resumeText;
        return llmService.generate(systemPrompt, userPrompt);
    }

    public AiTextResponse generateInterviewQuestions(Long userId, InterviewQuestionsRequest req) {
        requirePro(userId, "AI Interview Prep");
        String title = safe(req.jobTitle(), "Software Engineer");
        String jd = safe(req.jobDescription(), "");
        if (req.jobId() != null) {
            Job job = jobRepository.findById(req.jobId()).orElse(null);
            if (job != null) {
                title = job.getTitle();
                jd = job.getDescription() + "\nSkills: " + job.getSkillsRequired();
            }
        }
        String systemPrompt = """
                You are a senior hiring manager preparing an interview loop.
                Generate 8 targeted interview questions (5 technical/role-specific, 2 system/problem-solving, 1 behavioral)
                with a concise 2-line "What a strong answer covers" tip beneath each question. Use clean Markdown formatting.
                """;
        String userPrompt = "Role: " + title + "\nJob Description:\n" + jd;
        return llmService.generate(systemPrompt, userPrompt);
    }

    private void requirePro(Long userId, String feature) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> ApiException.notFound("User not found"));
        if (!user.isActivePro()) {
            throw ApiException.paymentRequired(feature + " is a JobConnect Pro feature. Upgrade to unlock unlimited AI tools!");
        }
    }

    private AtsScanResponse toResponse(AtsScan s, User user) {
        int remaining = user.isActivePro() ? -1
                : Math.max(0, props.limits().freeMonthlyAtsScans() - user.getMonthlyAtsScansUsed());
        List<AtsSuggestion> suggestions = List.of();
        if (s.getSuggestionsJson() != null && !s.getSuggestionsJson().isBlank()) {
            try {
                suggestions = objectMapper.readValue(s.getSuggestionsJson(), new TypeReference<>() {});
            } catch (Exception ignored) {}
        }
        return new AtsScanResponse(
                s.getId(),
                s.getJob() == null ? null : s.getJob().getId(),
                s.getJob() == null ? null : s.getJob().getTitle(),
                s.getResumeFilename(),
                s.getOverallScore(),
                s.getKeywordScore(),
                s.getFormattingScore(),
                s.getQuantificationScore(),
                s.getSectionScore(),
                userMapper.splitCsv(s.getMatchedKeywords()),
                userMapper.splitCsv(s.getMissingKeywords()),
                suggestions,
                remaining,
                s.getCreatedAt()
        );
    }

    private String safe(String s, String fallback) {
        return s == null || s.isBlank() ? fallback : s.trim();
    }
}
