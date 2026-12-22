package com.jobconnect.repository;

import com.jobconnect.entity.Resume;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface ResumeRepository extends JpaRepository<Resume, Long> {
    List<Resume> findByUserIdOrderByPrimaryDescUpdatedAtDesc(Long userId);
    Optional<Resume> findByIdAndUserId(Long id, Long userId);
    long countByUserId(Long userId);

    @Modifying
    @Query("UPDATE Resume r SET r.primary = false WHERE r.user.id = :userId")
    int clearPrimaryForUser(Long userId);
}
