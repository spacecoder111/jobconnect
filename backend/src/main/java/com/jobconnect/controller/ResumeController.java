package com.jobconnect.controller;

import com.jobconnect.dto.ApiResponse;
import com.jobconnect.dto.ResumeDtos.*;
import com.jobconnect.security.SecurityUtils;
import com.jobconnect.security.UserPrincipal;
import com.jobconnect.service.ResumeService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/resumes")
public class ResumeController {

    private final ResumeService resumeService;

    public ResumeController(ResumeService resumeService) {
        this.resumeService = resumeService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<ResumeResponse>>> listMyResumes() {
        return ResponseEntity.ok(ApiResponse.ok(resumeService.getMyResumes(SecurityUtils.getCurrentUserId())));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ResumeResponse>> getResume(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(resumeService.getResumeById(SecurityUtils.getCurrentUserId(), id)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<ResumeResponse>> createResume(@Valid @RequestBody SaveResumeRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Resume saved", resumeService.createBuiltResume(SecurityUtils.getCurrentUserId(), req)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<ResumeResponse>> updateResume(@PathVariable Long id, @Valid @RequestBody SaveResumeRequest req) {
        return ResponseEntity.ok(ApiResponse.ok("Resume updated", resumeService.updateBuiltResume(SecurityUtils.getCurrentUserId(), id, req)));
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<ResumeResponse>> uploadPdf(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "title", required = false) String title,
            @RequestParam(value = "primary", defaultValue = "false") boolean primary
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Resume uploaded and parsed successfully", resumeService.uploadPdfResume(SecurityUtils.getCurrentUserId(), title, file, primary)));
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<byte[]> downloadPdf(@PathVariable Long id) {
        UserPrincipal p = SecurityUtils.getCurrentPrincipal();
        ResumeService.DownloadPayload payload = resumeService.downloadResumePdf(p.getId(), p.getRole(), id);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + payload.filename() + "\"")
                .body(payload.bytes());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteResume(@PathVariable Long id) {
        resumeService.deleteResume(SecurityUtils.getCurrentUserId(), id);
        return ResponseEntity.ok(ApiResponse.okMessage("Resume deleted"));
    }
}
