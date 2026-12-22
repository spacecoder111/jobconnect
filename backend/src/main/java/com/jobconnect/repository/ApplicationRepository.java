package com.jobconnect.repository;

import com.jobconnect.entity.Application;
import com.jobconnect.entity.Enums.ApplicationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface ApplicationRepository extends JpaRepository<Application, Long> {
    boolean existsByJobIdAndCandidateId(Long jobId, Long candidateId);
    Optional<Application> findByJobIdAndCandidateId(Long jobId, Long candidateId);

    @Query("SELECT a FROM Application a JOIN FETCH a.job j JOIN FETCH j.company JOIN FETCH a.resume WHERE a.candidate.id = :candidateId ORDER BY a.appliedAt DESC")
    List<Application> findByCandidateIdWithDetails(Long candidateId);

    @Query("SELECT a FROM Application a JOIN FETCH a.candidate JOIN FETCH a.resume JOIN FETCH a.job j JOIN FETCH j.company WHERE a.job.id = :jobId ORDER BY a.atsScore DESC, a.appliedAt DESC")
    List<Application> findByJobIdRankedByAts(Long jobId);

    long countByJobId(Long jobId);
    long countByJobCompanyId(Long companyId);
    long countByJobCompanyIdAndStatus(Long companyId, ApplicationStatus status);
}
