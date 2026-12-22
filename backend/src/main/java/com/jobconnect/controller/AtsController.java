package com.jobconnect.controller;

import com.jobconnect.dto.ApiResponse;
import com.jobconnect.dto.AtsDtos.*;
import com.jobconnect.security.SecurityUtils;
import com.jobconnect.service.AtsService;
import com.jobconnect.service.LlmService;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/ats")
public class AtsController {

    private final AtsService atsService;
    private final LlmService llmService;

    public AtsController(AtsService atsService, LlmService llmService) {
        this.atsService = atsService;
        this.llmService = llmService;
    }

    @GetMapping("/ai-status")
    public ResponseEntity<ApiResponse<Map<String, Boolean>>> aiStatus() {
        return ResponseEntity.ok(ApiResponse.ok(Map.of("configured", llmService.isConfigured())));
    }

    @PostMapping(value = "/scan", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<AtsScanResponse>> scanResume(
            @RequestParam(value = "file", required = false) MultipartFile file,
            @RequestParam(value = "resumeId", required = false) Long resumeId,
            @RequestParam(value = "jobId", required = false) Long jobId,
            @RequestParam(value = "jobDescription", required = false) String jobDescription
    ) {
        AtsScanResponse result = atsService.scanResume(SecurityUtils.getCurrentUserId(), file, resumeId, jobId, jobDescription);
        return ResponseEntity.ok(ApiResponse.ok("ATS scan complete", result));
    }

    @GetMapping("/scans")
    public ResponseEntity<ApiResponse<List<AtsScanResponse>>> myScans() {
        return ResponseEntity.ok(ApiResponse.ok(atsService.getMyScans(SecurityUtils.getCurrentUserId())));
    }

    @PostMapping("/rewrite-bullets")
    public ResponseEntity<ApiResponse<AiTextResponse>> rewriteBullets(@Valid @RequestBody RewriteBulletsRequest req) {
        return ResponseEntity.ok(ApiResponse.ok("Bullets improved", atsService.rewriteBullets(SecurityUtils.getCurrentUserId(), req)));
    }

    @PostMapping("/cover-letter")
    public ResponseEntity<ApiResponse<AiTextResponse>> generateCoverLetter(@Valid @RequestBody CoverLetterRequest req) {
        return ResponseEntity.ok(ApiResponse.ok("Cover letter generated", atsService.generateCoverLetter(SecurityUtils.getCurrentUserId(), req)));
    }

    @PostMapping("/interview-questions")
    public ResponseEntity<ApiResponse<AiTextResponse>> generateInterviewQuestions(@Valid @RequestBody InterviewQuestionsRequest req) {
        return ResponseEntity.ok(ApiResponse.ok("Interview questions generated", atsService.generateInterviewQuestions(SecurityUtils.getCurrentUserId(), req)));
    }
}
