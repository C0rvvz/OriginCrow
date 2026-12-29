package com.origincrow.authservice.repository;

import com.origincrow.authservice.entity.EmailVerificationToken;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface EmailVerificationTokenRepository extends JpaRepository<EmailVerificationToken, Long> {

    Optional<EmailVerificationToken> findByTokenHash(String tokenHash);

    long countByUser_IdAndCreadoAfter(Long userId, LocalDateTime desde);

    Optional<EmailVerificationToken> findFirstByUser_IdOrderByCreadoDesc(Long userId);

    List<EmailVerificationToken> findByUser_IdAndUsadoIsNull(Long userId);

    long deleteByUser_Id(Long userId);
}
