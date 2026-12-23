package com.jobconnect.service;

import com.jobconnect.dto.ApplicationDtos.*;
import com.jobconnect.dto.AtsDtos.AtsAnalysisResult;
import com.jobconnect.entity.Application;
import com.jobconnect.entity.Company;
import com.jobconnect.entity.Enums.ApplicationStatus;
import com.jobconnect.entity.Enums.JobStatus;
import com.jobconnect.entity.Enums.Role;
import com.jobconnect.entity.Job;
import com.jobconnect.entity.Resume;
import com.jobconnect.entity.User;
import com.jobconnect.exception.ApiException;
import com.jobconnect.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ApplicationService {

    private final ApplicationRepository applicationRepository;
    private final JobRepository jobRepository;
    private final CompanyRepository companyRepository;
    private final ResumeRepository resumeRepository;
    private final UserRepository userRepository;
    private final AtsEngineService atsEngineService;
    private final EmailService emailService;
    private final UserMapper userMapper;

    public ApplicationService(
            ApplicationRepository applicationRepository,
            JobRepository jobRepository,
            CompanyRepository companyRepository,
            ResumeRepository resumeRepository,
            UserRepository userRepository,
            AtsEngineService atsEngineService,
            EmailService emailService,
            UserMapper userMapper
    ) {
        this.applicationRepository = applicationRepository;
        this.jobRepository = jobRepository;
        this.companyRepository = companyRepository;
        this.resumeRepository = resumeRepository;
        this.userRepository = userRepository;
        this.atsEngineService = atsEngineService;
        this.emailService = emailService;
        this.userMapper = userMapper;
    }

    @Transactional
    public ApplicationResponse apply(Long candidateId, Long jobId, ApplyRequest req) {
        if (applicationRepository.existsByJobIdAndCandidateId(jobId, candidateId)) {
            throw ApiException.conflict("You have already applied to this job");
        }
        User candidate = userRepository.findById(candidateId)
                .orElseThrow(() -> ApiException.notFound("User not found"));
        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> ApiException.notFound("Job not found"));
        if (job.getStatus() != JobStatus.ACTIVE) {
            throw ApiException.badRequest("This job is no longer accepting applications");
        }
        if (job.isExternal()) {
            throw ApiException.badRequest("This is a live external job listing. Please use 'Apply on Official Site' on the job page.");
        }
        Resume resume = resumeRepository.findByIdAndUserId(req.resumeId(), candidateId)
                .orElseThrow(() -> ApiException.notFound("Selected resume not found"));

        String jdText = job.getTitle() + "\n" + job.getSkillsRequired() + "\n" + job.getDescription()
                + (job.getRequirements() == null ? "" : "\n" + job.getRequirements());
        String resumeText = resume.getExtractedText() == null ? "" : resume.getExtractedText();

        AtsAnalysisResult analysis = atsEngineService.analyze(resumeText, jdText);

        Application app = new Application();
        app.setJob(job);
        app.setCandidate(candidate);
        app.setResume(resume);
        app.setCoverLetter(req.coverLetter() == null ? null : req.coverLetter().trim());
        app.setScreeningAnswersJson(req.screeningAnswers() == null ? null : userMapper.toJson(req.screeningAnswers()));
        app.setAtsScore(analysis.overallScore());
        app.setMatchedKeywords(String.join(",", analysis.matchedKeywords()));
        app.setMissingKeywords(String.join(",", analysis.missingKeywords()));
        app.setStatus(ApplicationStatus.APPLIED);

        app = applicationRepository.save(app);

        emailService.sendApplicationConfirmationEmail(
                candidate.getEmail(),
                candidate.getFullName(),
                job.getTitle(),
                job.getCompany().getName(),
                analysis.overallScore()
        );
        return userMapper.toApplicationResponse(app);
    }

    @Transactional(readOnly = true)
    public List<ApplicationResponse> getMyApplications(Long candidateId) {
        return applicationRepository.findByCandidateIdWithDetails(candidateId).stream()
                .map(userMapper::toApplicationResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ApplicationResponse> getJobApplicants(Long recruiterId, Role role, Long jobId) {
        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> ApiException.notFound("Job not found"));
        if (role != Role.ADMIN && (job.getCompany() == null || !job.getCompany().getRecruiter().getId().equals(recruiterId))) {
            throw ApiException.forbidden("You can only view applicants for your own jobs");
        }
        return applicationRepository.findByJobIdRankedByAts(jobId).stream()
                .map(userMapper::toApplicationResponse)
                .toList();
    }

    @Transactional
    public ApplicationResponse updateStatus(
            Long recruiterId,
            Role role,
            Long applicationId,
            UpdateApplicationStatusRequest req
    ) {
        Application app = applicationRepository.findById(applicationId)
                .orElseThrow(() -> ApiException.notFound("Application not found"));
        if (role != Role.ADMIN && !app.getJob().getCompany().getRecruiter().getId().equals(recruiterId)) {
            throw ApiException.forbidden("You can only update applications for your own jobs");
        }

        ApplicationStatus previous = app.getStatus();
        app.setStatus(req.status());
        if (req.interviewDetails() != null) {
            app.setInterviewDetails(req.interviewDetails().trim());
        }
        if (req.recruiterNotes() != null) {
            app.setRecruiterNotes(req.recruiterNotes().trim());
        }
        app = applicationRepository.save(app);

        if (previous != req.status() || (req.interviewDetails() != null && !req.interviewDetails().isBlank())) {
            emailService.sendApplicationStatusUpdateEmail(
                    app.getCandidate().getEmail(),
                    app.getCandidate().getFullName(),
                    app.getJob().getTitle(),
                    app.getJob().getCompany().getName(),
                    req.status(),
                    app.getInterviewDetails()
            );
        }
        return userMapper.toApplicationResponse(app);
    }

    @Transactional(readOnly = true)
    public RecruiterDashboardStats getRecruiterStats(Long recruiterId) {
        Company company = companyRepository.findByRecruiterId(recruiterId).orElse(null);
        if (company == null) {
            return new RecruiterDashboardStats(0, 0, 0, 0, 0, 0, false);
        }
        Long cid = company.getId();
        List<Job> jobs = jobRepository.findByCompanyIdOrderByCreatedAtDesc(cid);
        long activeJobs = jobs.stream().filter(j -> j.getStatus() == JobStatus.ACTIVE).count();
        long totalApps = applicationRepository.countByJobCompanyId(cid);
        long shortlisted = applicationRepository.countByJobCompanyIdAndStatus(cid, ApplicationStatus.SHORTLISTED);
        long interview = applicationRepository.countByJobCompanyIdAndStatus(cid, ApplicationStatus.INTERVIEW);
        long offered = applicationRepository.countByJobCompanyIdAndStatus(cid, ApplicationStatus.OFFERED);
        return new RecruiterDashboardStats(jobs.size(), activeJobs, totalApps, shortlisted, interview, offered, company.isVerified());
    }
}
