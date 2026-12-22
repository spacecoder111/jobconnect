package com.jobconnect.service;

import com.jobconnect.dto.AdminDtos.*;
import com.jobconnect.dto.JobDtos.JobResponse;
import com.jobconnect.dto.UserDtos.CompanyResponse;
import com.jobconnect.entity.Company;
import com.jobconnect.entity.Enums.JobStatus;
import com.jobconnect.entity.Enums.PaymentStatus;
import com.jobconnect.entity.Enums.PlanType;
import com.jobconnect.entity.Enums.Role;
import com.jobconnect.entity.Job;
import com.jobconnect.exception.ApiException;
import com.jobconnect.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AdminService {

    private final UserRepository userRepository;
    private final CompanyRepository companyRepository;
    private final JobRepository jobRepository;
    private final ApplicationRepository applicationRepository;
    private final PaymentRepository paymentRepository;
    private final UserMapper userMapper;

    public AdminService(
            UserRepository userRepository,
            CompanyRepository companyRepository,
            JobRepository jobRepository,
            ApplicationRepository applicationRepository,
            PaymentRepository paymentRepository,
            UserMapper userMapper
    ) {
        this.userRepository = userRepository;
        this.companyRepository = companyRepository;
        this.jobRepository = jobRepository;
        this.applicationRepository = applicationRepository;
        this.paymentRepository = paymentRepository;
        this.userMapper = userMapper;
    }

    @Transactional(readOnly = true)
    public AdminStatsResponse getStats() {
        return new AdminStatsResponse(
                userRepository.count(),
                userRepository.countByRole(Role.CANDIDATE),
                userRepository.countByRole(Role.RECRUITER),
                userRepository.countByPlanTypeNot(PlanType.FREE),
                jobRepository.count(),
                jobRepository.countByStatus(JobStatus.ACTIVE),
                companyRepository.countByVerifiedFalse(),
                applicationRepository.count(),
                paymentRepository.countByStatus(PaymentStatus.CAPTURED),
                paymentRepository.sumCapturedRevenuePaise()
        );
    }

    @Transactional(readOnly = true)
    public List<CompanyResponse> listCompanies() {
        return companyRepository.findAllByOrderByVerifiedAscCreatedAtDesc().stream()
                .map(userMapper::toCompanyResponse)
                .toList();
    }

    @Transactional
    public CompanyResponse verifyCompany(Long companyId, boolean verified) {
        Company company = companyRepository.findById(companyId)
                .orElseThrow(() -> ApiException.notFound("Company not found"));
        company.setVerified(verified);
        return userMapper.toCompanyResponse(companyRepository.save(company));
    }

    @Transactional(readOnly = true)
    public List<JobResponse> listAllJobs() {
        return jobRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(j -> userMapper.toJobResponse(j, applicationRepository.countByJobId(j.getId()), false, false))
                .toList();
    }

    @Transactional
    public JobResponse moderateJob(Long jobId, JobStatus status) {
        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> ApiException.notFound("Job not found"));
        job.setStatus(status);
        job = jobRepository.save(job);
        return userMapper.toJobResponse(job, applicationRepository.countByJobId(job.getId()), false, false);
    }
}
