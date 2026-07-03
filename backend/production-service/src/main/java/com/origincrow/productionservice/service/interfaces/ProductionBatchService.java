package com.origincrow.productionservice.service.interfaces;

import com.origincrow.productionservice.dto.ProductionBatchRequest;
import com.origincrow.productionservice.dto.ProductionBatchResponse;

import java.util.List;

public interface ProductionBatchService {

    ProductionBatchResponse createProductionBatch(ProductionBatchRequest request);

    List<ProductionBatchResponse> getAllProductionBatches();

    ProductionBatchResponse getProductionBatchById(Long id);

    List<ProductionBatchResponse> getProductionBatchesByCollectionId(Long collectionId);

    List<ProductionBatchResponse> getProductionBatchesByEstado(String estado);
}