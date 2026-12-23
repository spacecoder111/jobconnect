package com.jobconnect.controller;

import com.jobconnect.dto.AdminDtos.*;
import com.jobconnect.dto.ApiResponse;
import com.jobconnect.dto.JobDtos.JobResponse;
import com.jobconnect.dto.UserDtos.CompanyResponse;
import com.jobconnect.service.AdminService;
import com.jobconnect.service.ExternalJobSyncService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminService adminService;
    private final ExternalJobSyncService externalJobSyncService;

    public AdminController(AdminService adminService, ExternalJobSyncService externalJobSyncService) {
        this.adminService = adminService;
        this.externalJobSyncService = externalJobSyncService;
    }

    @PostMapping("/jobs/sync")
    public ResponseEntity<ApiResponse<ExternalJobSyncService.SyncSummary>> syncExternalJobs() {
        ExternalJobSyncService.SyncSummary summary = externalJobSyncService.syncAllSources();
        return ResponseEntity.ok(ApiResponse.ok("Synced " + summary.added() + " new live job(s) from " + summary.sources().size() + " sources", summary));
    }

    @GetMapping("/stats")
    public ResponseEntity<ApiResponse<AdminStatsResponse>> stats() {
        return ResponseEntity.ok(ApiResponse.ok(adminService.getStats()));
    }

    @GetMapping("/companies")
    public ResponseEntity<ApiResponse<List<CompanyResponse>>> companies() {
        return ResponseEntity.ok(ApiResponse.ok(adminService.listCompanies()));
    }

    @PatchMapping("/companies/{companyId}/verify")
    public ResponseEntity<ApiResponse<CompanyResponse>> verifyCompany(
            @PathVariable Long companyId,
            @Valid @RequestBody VerifyCompanyRequest req
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                req.verified() ? "Company verified" : "Verification revoked",
                adminService.verifyCompany(companyId, req.verified())
        ));
    }

    @GetMapping("/jobs")
    public ResponseEntity<ApiResponse<List<JobResponse>>> jobs() {
        return ResponseEntity.ok(ApiResponse.ok(adminService.listAllJobs()));
    }

    @PatchMapping("/jobs/{jobId}/moderate")
    public ResponseEntity<ApiResponse<JobResponse>> moderateJob(
            @PathVariable Long jobId,
            @Valid @RequestBody ModerateJobRequest req
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Job status updated", adminService.moderateJob(jobId, req.status())));
    }
}
