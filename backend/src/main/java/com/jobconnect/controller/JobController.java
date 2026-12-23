package com.jobconnect.controller;

import com.jobconnect.dto.ApiResponse;
import com.jobconnect.dto.JobDtos.*;
import com.jobconnect.entity.Enums.JobType;
import com.jobconnect.entity.Enums.WorkMode;
import com.jobconnect.security.SecurityUtils;
import com.jobconnect.security.UserPrincipal;
import com.jobconnect.service.ExternalJobSyncService;
import com.jobconnect.service.JobService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/jobs")
public class JobController {

    private final JobService jobService;
    private final ExternalJobSyncService externalJobSyncService;

    public JobController(JobService jobService, ExternalJobSyncService externalJobSyncService) {
        this.jobService = jobService;
        this.externalJobSyncService = externalJobSyncService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PagedResponse<JobResponse>>> searchJobs(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String location,
            @RequestParam(required = false) WorkMode workMode,
            @RequestParam(required = false) JobType jobType,
            @RequestParam(required = false) Integer minSalary,
            @RequestParam(required = false) Integer maxExperience,
            @RequestParam(required = false) String skill,
            @RequestParam(required = false) Integer postedWithinDays,
            @RequestParam(required = false) String source,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size
    ) {
        Long userId = SecurityUtils.getCurrentUserIdOrNull();
        return ResponseEntity.ok(ApiResponse.ok(
                jobService.searchJobs(keyword, location, workMode, jobType, minSalary, maxExperience, skill, postedWithinDays, source, page, size, userId)
        ));
    }

    @GetMapping("/sync-status")
    public ResponseEntity<ApiResponse<Map<String, Object>>> syncStatus() {
        Map<String, Object> info = new LinkedHashMap<>();
        info.put("lastSyncedAt", externalJobSyncService.getLastSyncedAt());
        info.put("sources", List.of("REMOTIVE", "JOBICY", "ARBEITNOW", "DIRECT"));
        return ResponseEntity.ok(ApiResponse.ok(info));
    }

    @GetMapping("/saved")
    public ResponseEntity<ApiResponse<List<JobResponse>>> getSavedJobs() {
        return ResponseEntity.ok(ApiResponse.ok(jobService.getSavedJobs(SecurityUtils.getCurrentUserId())));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<JobResponse>> getJob(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(jobService.getJobById(id, SecurityUtils.getCurrentUserIdOrNull())));
    }

    @PostMapping("/{id}/save")
    public ResponseEntity<ApiResponse<Map<String, Boolean>>> toggleSave(@PathVariable Long id) {
        boolean saved = jobService.toggleSaveJob(SecurityUtils.getCurrentUserId(), id);
        return ResponseEntity.ok(ApiResponse.ok(saved ? "Job saved" : "Job removed from saved", Map.of("saved", saved)));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('RECRUITER', 'ADMIN')")
    public ResponseEntity<ApiResponse<JobResponse>> createJob(@Valid @RequestBody JobRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Job posted successfully", jobService.createJob(SecurityUtils.getCurrentUserId(), req)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('RECRUITER', 'ADMIN')")
    public ResponseEntity<ApiResponse<JobResponse>> updateJob(@PathVariable Long id, @Valid @RequestBody JobRequest req) {
        UserPrincipal p = SecurityUtils.getCurrentPrincipal();
        return ResponseEntity.ok(ApiResponse.ok("Job updated", jobService.updateJob(p.getId(), p.getRole(), id, req)));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('RECRUITER', 'ADMIN')")
    public ResponseEntity<ApiResponse<Void>> deleteJob(@PathVariable Long id) {
        UserPrincipal p = SecurityUtils.getCurrentPrincipal();
        jobService.deleteJob(p.getId(), p.getRole(), id);
        return ResponseEntity.ok(ApiResponse.okMessage("Job deleted"));
    }
}
