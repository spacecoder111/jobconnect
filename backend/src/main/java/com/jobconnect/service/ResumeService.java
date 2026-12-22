package com.jobconnect.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jobconnect.config.AppProperties;
import com.jobconnect.dto.ResumeDtos.*;
import com.jobconnect.entity.Enums.ResumeSourceType;
import com.jobconnect.entity.Enums.Role;
import com.jobconnect.entity.Resume;
import com.jobconnect.entity.User;
import com.jobconnect.exception.ApiException;
import com.jobconnect.repository.ApplicationRepository;
import com.jobconnect.repository.ResumeRepository;
import com.jobconnect.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@Service
public class ResumeService {

    private static final long MAX_PDF_BYTES = 5L * 1024L * 1024L;

    private final ResumeRepository resumeRepository;
    private final UserRepository userRepository;
    private final ApplicationRepository applicationRepository;
    private final PdfService pdfService;
    private final StorageService storageService;
    private final ObjectMapper objectMapper;
    private final AppProperties props;

    public ResumeService(
            ResumeRepository resumeRepository,
            UserRepository userRepository,
            ApplicationRepository applicationRepository,
            PdfService pdfService,
            StorageService storageService,
            ObjectMapper objectMapper,
            AppProperties props
    ) {
        this.resumeRepository = resumeRepository;
        this.userRepository = userRepository;
        this.applicationRepository = applicationRepository;
        this.pdfService = pdfService;
        this.storageService = storageService;
        this.objectMapper = objectMapper;
        this.props = props;
    }

    @Transactional(readOnly = true)
    public List<ResumeResponse> getMyResumes(Long userId) {
        return resumeRepository.findByUserIdOrderByPrimaryDescUpdatedAtDesc(userId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ResumeResponse getResumeById(Long userId, Long resumeId) {
        Resume resume = resumeRepository.findByIdAndUserId(resumeId, userId)
                .orElseThrow(() -> ApiException.notFound("Resume not found"));
        return toResponse(resume);
    }

    @Transactional
    public ResumeResponse createBuiltResume(Long userId, SaveResumeRequest req) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> ApiException.notFound("User not found"));
        enforceResumeLimit(user);

        Resume resume = new Resume();
        resume.setUser(user);
        resume.setTitle(req.title().trim());
        resume.setSourceType(ResumeSourceType.BUILT);
        resume.setStructuredJson(serialize(req.content()));
        resume.setExtractedText(pdfService.flattenResumeToText(req.content()));

        long existing = resumeRepository.countByUserId(userId);
        if (req.primary() || existing == 0) {
            resumeRepository.clearPrimaryForUser(userId);
            resume.setPrimary(true);
        }
        return toResponse(resumeRepository.save(resume));
    }

    @Transactional
    public ResumeResponse updateBuiltResume(Long userId, Long resumeId, SaveResumeRequest req) {
        Resume resume = resumeRepository.findByIdAndUserId(resumeId, userId)
                .orElseThrow(() -> ApiException.notFound("Resume not found"));
        resume.setTitle(req.title().trim());
        if (req.content() != null) {
            resume.setStructuredJson(serialize(req.content()));
            resume.setExtractedText(pdfService.flattenResumeToText(req.content()));
        }
        if (req.primary()) {
            resumeRepository.clearPrimaryForUser(userId);
            resume.setPrimary(true);
        }
        return toResponse(resumeRepository.save(resume));
    }

    @Transactional
    public ResumeResponse uploadPdfResume(Long userId, String title, MultipartFile file, boolean primary) {
        if (file == null || file.isEmpty()) {
            throw ApiException.badRequest("Please select a PDF file to upload");
        }
        if (file.getSize() > MAX_PDF_BYTES) {
            throw ApiException.badRequest("Resume PDF must be 5 MB or smaller");
        }
        String origName = file.getOriginalFilename() == null ? "resume.pdf" : file.getOriginalFilename();
        if (!origName.toLowerCase().endsWith(".pdf")) {
            throw ApiException.badRequest("Only .pdf resume files are supported");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> ApiException.notFound("User not found"));
        enforceResumeLimit(user);

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            throw ApiException.badRequest("Failed to read uploaded PDF file");
        }

        String extractedText = pdfService.extractTextFromPdf(bytes);
        String storageKey = storageService.store(bytes, "resumes", "pdf", "application/pdf");

        Resume resume = new Resume();
        resume.setUser(user);
        resume.setTitle(title != null && !title.isBlank() ? title.trim() : origName.replaceAll("\\.pdf$", ""));
        resume.setSourceType(ResumeSourceType.UPLOADED);
        resume.setOriginalFilename(sanitizeFilename(origName));
        resume.setFilePath(storageKey);
        resume.setExtractedText(extractedText);

        long existing = resumeRepository.countByUserId(userId);
        if (primary || existing == 0) {
            resumeRepository.clearPrimaryForUser(userId);
            resume.setPrimary(true);
        }
        return toResponse(resumeRepository.save(resume));
    }

    @Transactional
    public void deleteResume(Long userId, Long resumeId) {
        Resume resume = resumeRepository.findByIdAndUserId(resumeId, userId)
                .orElseThrow(() -> ApiException.notFound("Resume not found"));
        if (resume.getFilePath() != null) {
            storageService.delete(resume.getFilePath());
        }
        resumeRepository.delete(resume);
    }

    @Transactional(readOnly = true)
    public DownloadPayload downloadResumePdf(Long requesterId, Role requesterRole, Long resumeId) {
        Resume resume = resumeRepository.findById(resumeId)
                .orElseThrow(() -> ApiException.notFound("Resume not found"));

        boolean isOwner = resume.getUser().getId().equals(requesterId);
        boolean isAuthorizedRecruiter = (requesterRole == Role.RECRUITER || requesterRole == Role.ADMIN);
        if (!isOwner && !isAuthorizedRecruiter) {
            throw ApiException.forbidden("You are not authorized to download this resume");
        }
        // Recruiters can only download a candidate's resume if the candidate applied to one of their jobs
        if (!isOwner && requesterRole == Role.RECRUITER) {
            boolean appliedToRecruiter = applicationRepository.findByCandidateIdWithDetails(resume.getUser().getId()).stream()
                    .anyMatch(a -> a.getJob().getCompany().getRecruiter().getId().equals(requesterId)
                            && a.getResume().getId().equals(resumeId));
            if (!appliedToRecruiter) {
                throw ApiException.forbidden("You can only download resumes of candidates who applied to your jobs");
            }
        }

        String filename = sanitizeFilename(resume.getTitle().replaceAll("\\s+", "_")) + ".pdf";
        if (resume.getSourceType() == ResumeSourceType.UPLOADED && resume.getFilePath() != null) {
            return new DownloadPayload(filename, storageService.load(resume.getFilePath()));
        }
        ResumeContent content = deserialize(resume.getStructuredJson());
        if (content == null) {
            throw ApiException.badRequest("This resume has no content to export");
        }
        boolean includeWatermark = !resume.getUser().isActivePro();
        return new DownloadPayload(filename, pdfService.generateAtsResumePdf(content, includeWatermark));
    }

    public record DownloadPayload(String filename, byte[] bytes) {}

    private void enforceResumeLimit(User user) {
        long count = resumeRepository.countByUserId(user.getId());
        int max = user.isActivePro() ? props.limits().proMaxResumes() : props.limits().freeMaxResumes();
        if (count >= max) {
            if (!user.isActivePro()) {
                throw ApiException.paymentRequired(
                        "Free plan allows 1 saved resume. Upgrade to JobConnect Pro to save up to " + props.limits().proMaxResumes() + " resume versions!"
                );
            }
            throw ApiException.badRequest("Maximum limit of " + max + " resumes reached. Delete an older version first.");
        }
    }

    public ResumeResponse toResponse(Resume r) {
        String preview = r.getExtractedText() == null ? "" :
                (r.getExtractedText().length() > 300 ? r.getExtractedText().substring(0, 300) + "..." : r.getExtractedText());
        return new ResumeResponse(
                r.getId(),
                r.getTitle(),
                r.getSourceType(),
                r.getSourceType() == ResumeSourceType.BUILT ? deserialize(r.getStructuredJson()) : null,
                r.getOriginalFilename(),
                preview,
                r.isPrimary(),
                r.getFilePath() != null,
                r.getCreatedAt(),
                r.getUpdatedAt()
        );
    }

    private String serialize(ResumeContent content) {
        try {
            return objectMapper.writeValueAsString(content);
        } catch (Exception e) {
            throw ApiException.badRequest("Invalid resume content JSON");
        }
    }

    private ResumeContent deserialize(String json) {
        if (json == null || json.isBlank()) return null;
        try {
            return objectMapper.readValue(json, ResumeContent.class);
        } catch (Exception e) {
            return null;
        }
    }

    private String sanitizeFilename(String name) {
        return name.replaceAll("[^a-zA-Z0-9._-]", "_");
    }
}
