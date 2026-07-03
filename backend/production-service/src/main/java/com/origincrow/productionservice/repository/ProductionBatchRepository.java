package com.origincrow.productionservice.repository;

import com.origincrow.productionservice.entity.ProductionBatch;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProductionBatchRepository extends JpaRepository<ProductionBatch, Long> {

    List<ProductionBatch> findByCollectionId(Long collectionId);

    List<ProductionBatch> findByProductId(Long productId);

    List<ProductionBatch> findByDesignId(Long designId);

    List<ProductionBatch> findByEstado(String estado);
}