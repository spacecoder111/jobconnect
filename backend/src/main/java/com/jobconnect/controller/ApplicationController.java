package com.jobconnect.controller;

import com.jobconnect.dto.ApiResponse;
import com.jobconnect.dto.ApplicationDtos.*;
import com.jobconnect.dto.JobDtos.JobResponse;
import com.jobconnect.security.SecurityUtils;
import com.jobconnect.security.UserPrincipal;
import com.jobconnect.service.ApplicationService;
import com.jobconnect.service.JobService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class ApplicationController {

    private final ApplicationService applicationService;
    private final JobService jobService;

    public ApplicationController(ApplicationService applicationService, JobService jobService) {
        this.applicationService = applicationService;
        this.jobService = jobService;
    }

    @PostMapping("/jobs/{jobId}/apply")
    public ResponseEntity<ApiResponse<ApplicationResponse>> apply(
            @PathVariable Long jobId,
            @Valid @RequestBody ApplyRequest req
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Application submitted successfully!", applicationService.apply(SecurityUtils.getCurrentUserId(), jobId, req)));
    }

    @GetMapping("/applications/me")
    public ResponseEntity<ApiResponse<List<ApplicationResponse>>> myApplications() {
        return ResponseEntity.ok(ApiResponse.ok(applicationService.getMyApplications(SecurityUtils.getCurrentUserId())));
    }

    @GetMapping("/recruiter/stats")
    @PreAuthorize("hasAnyRole('RECRUITER', 'ADMIN')")
    public ResponseEntity<ApiResponse<RecruiterDashboardStats>> recruiterStats() {
        return ResponseEntity.ok(ApiResponse.ok(applicationService.getRecruiterStats(SecurityUtils.getCurrentUserId())));
    }

    @GetMapping("/recruiter/jobs")
    @PreAuthorize("hasAnyRole('RECRUITER', 'ADMIN')")
    public ResponseEntity<ApiResponse<List<JobResponse>>> recruiterJobs() {
        return ResponseEntity.ok(ApiResponse.ok(jobService.getRecruiterJobs(SecurityUtils.getCurrentUserId())));
    }

    @GetMapping("/recruiter/jobs/{jobId}/applicants")
    @PreAuthorize("hasAnyRole('RECRUITER', 'ADMIN')")
    public ResponseEntity<ApiResponse<List<ApplicationResponse>>> jobApplicants(@PathVariable Long jobId) {
        UserPrincipal p = SecurityUtils.getCurrentPrincipal();
        return ResponseEntity.ok(ApiResponse.ok(applicationService.getJobApplicants(p.getId(), p.getRole(), jobId)));
    }

    @PatchMapping("/recruiter/applications/{applicationId}/status")
    @PreAuthorize("hasAnyRole('RECRUITER', 'ADMIN')")
    public ResponseEntity<ApiResponse<ApplicationResponse>> updateStatus(
            @PathVariable Long applicationId,
            @Valid @RequestBody UpdateApplicationStatusRequest req
    ) {
        UserPrincipal p = SecurityUtils.getCurrentPrincipal();
        return ResponseEntity.ok(ApiResponse.ok("Candidate status updated", applicationService.updateStatus(p.getId(), p.getRole(), applicationId, req)));
    }
}
