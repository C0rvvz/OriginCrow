package com.origincrow.productionservice.service.interfaces;

import com.origincrow.productionservice.dto.ProductionStepRequest;
import com.origincrow.productionservice.dto.ProductionStepResponse;
import com.origincrow.productionservice.dto.ProductionStepUpdateRequest;

import java.util.List;

public interface ProductionStepService {

    ProductionStepResponse createProductionStep(ProductionStepRequest request);

    List<ProductionStepResponse> getAllProductionSteps();

    ProductionStepResponse getProductionStepById(Long id);

    List<ProductionStepResponse> getProductionStepsByGarmentUnit(Long garmentUnitId);

    List<ProductionStepResponse> getProductionStepsByEstado(String estado);

    ProductionStepResponse updateProductionStep(Long id, ProductionStepUpdateRequest request);

    ProductionStepResponse completeProductionStep(Long id, ProductionStepUpdateRequest request);
}