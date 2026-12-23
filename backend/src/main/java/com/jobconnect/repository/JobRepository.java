package com.jobconnect.repository;

import com.jobconnect.entity.Enums.JobStatus;
import com.jobconnect.entity.Job;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface JobRepository extends JpaRepository<Job, Long>, JpaSpecificationExecutor<Job> {
    Optional<Job> findBySlug(String slug);
    Optional<Job> findBySourceAndExternalId(String source, String externalId);
    List<Job> findByCompanyIdOrderByCreatedAtDesc(Long companyId);
    Page<Job> findByStatusOrderByCreatedAtDesc(JobStatus status, Pageable pageable);
    List<Job> findAllByOrderByCreatedAtDesc();
    long countByStatus(JobStatus status);
    long countBySourceNot(String source);
    long countByCompanyId(Long companyId);

    @Modifying
    @Query("UPDATE Job j SET j.viewsCount = j.viewsCount + 1 WHERE j.id = :jobId")
    int incrementViews(Long jobId);

    @Modifying
    @Query("DELETE FROM Job j WHERE j.source <> 'DIRECT' AND j.createdAt < :cutoff")
    int pruneOldExternalJobs(Instant cutoff);
}
