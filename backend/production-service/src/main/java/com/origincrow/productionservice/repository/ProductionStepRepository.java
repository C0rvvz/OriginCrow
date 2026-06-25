package com.origincrow.productionservice.repository;

import com.origincrow.productionservice.entity.ProductionStep;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProductionStepRepository extends JpaRepository<ProductionStep, Long> {

    List<ProductionStep> findByGarmentUnitId(Long garmentUnitId);

    List<ProductionStep> findByEstado(String estado);

    List<ProductionStep> findByNombrePaso(String nombrePaso);

    List<ProductionStep> findByResponsableId(Long responsableId);

    List<ProductionStep> findByGarmentUnitIdAndEstado(Long garmentUnitId, String estado);

    Optional<ProductionStep> findByGarmentUnitIdAndNombrePaso(Long garmentUnitId, String nombrePaso);
}