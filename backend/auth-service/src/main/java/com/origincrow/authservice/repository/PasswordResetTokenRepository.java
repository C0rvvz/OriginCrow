package com.origincrow.authservice.repository;

import com.origincrow.authservice.entity.PasswordResetToken;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, Long> {

    Optional<PasswordResetToken> findByTokenHash(String tokenHash);

    long countByUser_IdAndCreadoAfter(Long userId, LocalDateTime desde);

    List<PasswordResetToken> findByUser_IdAndUsadoIsNull(Long userId);

    long deleteByUser_Id(Long userId);
}
