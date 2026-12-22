package com.jobconnect.repository;

import com.jobconnect.entity.AtsScan;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AtsScanRepository extends JpaRepository<AtsScan, Long> {
    List<AtsScan> findTop20ByUserIdOrderByCreatedAtDesc(Long userId);
}
