package com.jobconnect.repository;

import com.jobconnect.entity.Enums.TokenType;
import com.jobconnect.entity.User;
import com.jobconnect.entity.VerificationToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface VerificationTokenRepository extends JpaRepository<VerificationToken, Long> {
    Optional<VerificationToken> findTopByUserAndTypeAndUsedFalseOrderByCreatedAtDesc(User user, TokenType type);
    Optional<VerificationToken> findByTokenHashAndTypeAndUsedFalse(String tokenHash, TokenType type);

    @Modifying
    @Query("UPDATE VerificationToken t SET t.used = true WHERE t.user = :user AND t.type = :type AND t.used = false")
    int invalidateActiveTokens(User user, TokenType type);
}
