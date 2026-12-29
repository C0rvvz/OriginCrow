package com.origincrow.qrservice.repository;

import com.origincrow.qrservice.entity.GarmentClaim;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface GarmentClaimRepository extends JpaRepository<GarmentClaim, Long> {

    Optional<GarmentClaim> findByGarmentUnitId(Long garmentUnitId);

    List<GarmentClaim> findByCustomerIdOrderByFechaVinculacionDescIdDesc(Long customerId);

    boolean existsByGarmentUnitId(Long garmentUnitId);
}
