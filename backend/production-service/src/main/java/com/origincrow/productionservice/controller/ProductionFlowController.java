package com.origincrow.productionservice.controller;

import com.origincrow.productionservice.dto.FinishProductionResponse;
import com.origincrow.productionservice.service.interfaces.ProductionFlowService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/production-steps")
@RequiredArgsConstructor
public class ProductionFlowController {

    private final ProductionFlowService productionFlowService;

    /** HU14: termina la producción si el checklist obligatorio está completo. */
    @PostMapping("/garment-unit/{garmentUnitId}/finish")
    public ResponseEntity<FinishProductionResponse> finishProduction(@PathVariable Long garmentUnitId) {
        return ResponseEntity.ok(productionFlowService.finishProduction(garmentUnitId));
    }
}
