package com.origincrow.authservice.repository;

import com.origincrow.authservice.entity.RevokedToken;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;

public interface RevokedTokenRepository extends JpaRepository<RevokedToken, Long> {

    boolean existsByTokenHash(String tokenHash);

    void deleteByFechaExpiracionBefore(LocalDateTime fecha);
}