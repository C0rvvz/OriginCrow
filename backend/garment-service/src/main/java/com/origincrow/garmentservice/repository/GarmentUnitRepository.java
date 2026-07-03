package com.origincrow.garmentservice.repository;

import com.origincrow.garmentservice.entity.GarmentUnit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface GarmentUnitRepository extends JpaRepository<GarmentUnit, Long> {

    List<GarmentUnit> findByProductId(Long productId);

    List<GarmentUnit> findByCollectionId(Long collectionId);

    List<GarmentUnit> findByProductionBatchId(Long productionBatchId);

    List<GarmentUnit> findByDesignId(Long designId);

    List<GarmentUnit> findByEstadoProduccion(String estadoProduccion);

    List<GarmentUnit> findByEstadoComercial(String estadoComercial);

    List<GarmentUnit> findByUbicacionActual(String ubicacionActual);

    boolean existsByCollectionIdAndNumeroEdicion(Long collectionId, Integer numeroEdicion);
}