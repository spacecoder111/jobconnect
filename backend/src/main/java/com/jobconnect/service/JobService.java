package com.jobconnect.service;

import com.jobconnect.dto.JobDtos.*;
import com.jobconnect.entity.Company;
import com.jobconnect.entity.Enums.JobStatus;
import com.jobconnect.entity.Enums.JobType;
import com.jobconnect.entity.Enums.Role;
import com.jobconnect.entity.Enums.WorkMode;
import com.jobconnect.entity.Job;
import com.jobconnect.entity.SavedJob;
import com.jobconnect.entity.User;
import com.jobconnect.exception.ApiException;
import com.jobconnect.repository.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.util.*;

@Service
public class JobService {

    private final JobRepository jobRepository;
    private final CompanyRepository companyRepository;
    private final ApplicationRepository applicationRepository;
    private final SavedJobRepository savedJobRepository;
    private final UserRepository userRepository;
    private final UserMapper userMapper;

    public JobService(
            JobRepository jobRepository,
            CompanyRepository companyRepository,
            ApplicationRepository applicationRepository,
            SavedJobRepository savedJobRepository,
            UserRepository userRepository,
            UserMapper userMapper
    ) {
        this.jobRepository = jobRepository;
        this.companyRepository = companyRepository;
        this.applicationRepository = applicationRepository;
        this.savedJobRepository = savedJobRepository;
        this.userRepository = userRepository;
        this.userMapper = userMapper;
    }

    @Transactional(readOnly = true)
    public PagedResponse<JobResponse> searchJobs(
            String keyword,
            String location,
            WorkMode workMode,
            JobType jobType,
            Integer minSalary,
            Integer maxExperience,
            String skill,
            Integer postedWithinDays,
            String source,
            int page,
            int size,
            Long currentUserId
    ) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(50, Math.max(1, size));

        Specification<Job> spec = JobSpecification.withFilters(
                keyword, location, workMode, jobType, minSalary, maxExperience, skill, postedWithinDays, source
        );
        Page<Job> result = jobRepository.findAll(spec, PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "publishedAt", "createdAt")));

        Set<Long> savedIds = currentUserId != null
                ? savedJobRepository.findSavedJobIdsByUserId(currentUserId)
                : Collections.emptySet();

        List<JobResponse> items = result.getContent().stream().map(j -> {
            long appCount = applicationRepository.countByJobId(j.getId());
            boolean saved = savedIds.contains(j.getId());
            boolean applied = currentUserId != null && applicationRepository.existsByJobIdAndCandidateId(j.getId(), currentUserId);
            return userMapper.toJobResponse(j, appCount, saved, applied);
        }).toList();

        return new PagedResponse<>(
                items,
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages(),
                result.isLast()
        );
    }

    @Transactional
    public JobResponse getJobById(Long id, Long currentUserId) {
        Job job = jobRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Job not found"));
        jobRepository.incrementViews(id);
        long appCount = applicationRepository.countByJobId(id);
        boolean saved = currentUserId != null && savedJobRepository.existsByUserIdAndJobId(currentUserId, id);
        boolean applied = currentUserId != null && applicationRepository.existsByJobIdAndCandidateId(id, currentUserId);
        return userMapper.toJobResponse(job, appCount, saved, applied);
    }

    @Transactional
    public JobResponse createJob(Long recruiterId, JobRequest req) {
        Company company = companyRepository.findByRecruiterId(recruiterId)
                .orElseThrow(() -> ApiException.badRequest("Please complete your company profile before posting a job"));

        Job job = new Job();
        job.setCompany(company);
        applyJobRequest(job, req);
        job.setSlug(generateSlug(req.title()));
        job.setSource("DIRECT");
        job.setPublishedAt(java.time.Instant.now());
        job.setStatus(req.status() == null ? JobStatus.ACTIVE : req.status());
        job = jobRepository.save(job);
        return userMapper.toJobResponse(job, 0, false, false);
    }

    @Transactional
    public JobResponse updateJob(Long userId, Role role, Long jobId, JobRequest req) {
        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> ApiException.notFound("Job not found"));
        if (role != Role.ADMIN && (job.getCompany() == null || !job.getCompany().getRecruiter().getId().equals(userId))) {
            throw ApiException.forbidden("You can only edit jobs posted by your company");
        }
        applyJobRequest(job, req);
        if (req.status() != null) {
            job.setStatus(req.status());
        }
        job = jobRepository.save(job);
        return userMapper.toJobResponse(job, applicationRepository.countByJobId(job.getId()), false, false);
    }

    @Transactional
    public void deleteJob(Long userId, Role role, Long jobId) {
        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> ApiException.notFound("Job not found"));
        if (role != Role.ADMIN && (job.getCompany() == null || !job.getCompany().getRecruiter().getId().equals(userId))) {
            throw ApiException.forbidden("You can only delete jobs posted by your company");
        }
        jobRepository.delete(job);
    }

    @Transactional(readOnly = true)
    public List<JobResponse> getRecruiterJobs(Long recruiterId) {
        Company company = companyRepository.findByRecruiterId(recruiterId).orElse(null);
        if (company == null) return List.of();
        return jobRepository.findByCompanyIdOrderByCreatedAtDesc(company.getId()).stream()
                .map(j -> userMapper.toJobResponse(j, applicationRepository.countByJobId(j.getId()), false, false))
                .toList();
    }

    @Transactional
    public boolean toggleSaveJob(Long userId, Long jobId) {
        Optional<SavedJob> existing = savedJobRepository.findByUserIdAndJobId(userId, jobId);
        if (existing.isPresent()) {
            savedJobRepository.delete(existing.get());
            return false;
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> ApiException.notFound("User not found"));
        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> ApiException.notFound("Job not found"));
        SavedJob sj = new SavedJob();
        sj.setUser(user);
        sj.setJob(job);
        savedJobRepository.save(sj);
        return true;
    }

    @Transactional(readOnly = true)
    public List<JobResponse> getSavedJobs(Long userId) {
        return savedJobRepository.findByUserIdWithJob(userId).stream()
                .map(s -> {
                    Job j = s.getJob();
                    long appCount = applicationRepository.countByJobId(j.getId());
                    boolean applied = applicationRepository.existsByJobIdAndCandidateId(j.getId(), userId);
                    return userMapper.toJobResponse(j, appCount, true, applied);
                })
                .toList();
    }

    private void applyJobRequest(Job job, JobRequest req) {
        job.setTitle(req.title().trim());
        job.setDescription(req.description().trim());
        job.setRequirements(req.requirements() == null ? null : req.requirements().trim());
        job.setSkillsRequired(req.skillsRequired().trim());
        List<String> cleanQuestions = req.screeningQuestions() == null ? List.of()
                : req.screeningQuestions().stream().map(String::trim).filter(s -> !s.isEmpty()).toList();
        job.setScreeningQuestionsJson(userMapper.toJson(cleanQuestions));
        job.setLocation(req.location().trim());
        job.setWorkMode(req.workMode());
        job.setJobType(req.jobType());
        job.setMinSalary(req.minSalary());
        job.setMaxSalary(req.maxSalary());
        job.setCurrency(req.currency() == null || req.currency().isBlank() ? "INR" : req.currency().trim().toUpperCase());
        job.setExperienceMin(req.experienceMin());
        job.setExperienceMax(req.experienceMax());
        job.setDeadline(req.deadline());
    }

    private String generateSlug(String title) {
        String normalized = Normalizer.normalize(title, Normalizer.Form.NFD)
                .replaceAll("[^\\p{ASCII}]", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-|-$", "");
        String suffix = UUID.randomUUID().toString().substring(0, 6);
        return (normalized.length() > 180 ? normalized.substring(0, 180) : normalized) + "-" + suffix;
    }
}
