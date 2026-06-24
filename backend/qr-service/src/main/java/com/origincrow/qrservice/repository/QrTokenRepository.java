package com.origincrow.qrservice.repository;

import com.origincrow.qrservice.entity.QrToken;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface QrTokenRepository extends JpaRepository<QrToken, Long> {

    Optional<QrToken> findByToken(String token);

    boolean existsByToken(String token);

    Optional<QrToken> findByGarmentUnitId(Long garmentUnitId);
}