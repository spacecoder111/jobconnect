package com.jobconnect.repository;

import com.jobconnect.entity.SavedJob;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface SavedJobRepository extends JpaRepository<SavedJob, Long> {
    boolean existsByUserIdAndJobId(Long userId, Long jobId);
    Optional<SavedJob> findByUserIdAndJobId(Long userId, Long jobId);

    @Query("SELECT s FROM SavedJob s JOIN FETCH s.job j LEFT JOIN FETCH j.company WHERE s.user.id = :userId ORDER BY s.createdAt DESC")
    List<SavedJob> findByUserIdWithJob(Long userId);

    @Query("SELECT s.job.id FROM SavedJob s WHERE s.user.id = :userId")
    Set<Long> findSavedJobIdsByUserId(Long userId);
}
