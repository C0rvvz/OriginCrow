package com.origincrow.productionservice.service.interfaces;

import com.origincrow.productionservice.dto.FinishProductionResponse;

public interface ProductionFlowService {

    FinishProductionResponse finishProduction(Long garmentUnitId);
}
