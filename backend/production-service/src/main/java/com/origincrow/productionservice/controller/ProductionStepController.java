package com.origincrow.productionservice.controller;

import com.origincrow.productionservice.dto.ProductionStepRequest;
import com.origincrow.productionservice.dto.ProductionStepResponse;
import com.origincrow.productionservice.dto.ProductionStepUpdateRequest;
import com.origincrow.productionservice.service.interfaces.ProductionStepService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/production-steps")
@RequiredArgsConstructor
public class ProductionStepController {

    private final ProductionStepService productionStepService;

    @PostMapping
    public ResponseEntity<ProductionStepResponse> createProductionStep(
            @Valid @RequestBody ProductionStepRequest request
    ) {
        ProductionStepResponse response = productionStepService.createProductionStep(request);
        return ResponseEntity.ok(response);
    }

    @GetMapping
    public ResponseEntity<List<ProductionStepResponse>> getAllProductionSteps() {
        List<ProductionStepResponse> response = productionStepService.getAllProductionSteps();
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProductionStepResponse> getProductionStepById(@PathVariable Long id) {
        ProductionStepResponse response = productionStepService.getProductionStepById(id);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/garment-unit/{garmentUnitId}")
    public ResponseEntity<List<ProductionStepResponse>> getProductionStepsByGarmentUnit(
            @PathVariable Long garmentUnitId
    ) {
        List<ProductionStepResponse> response = productionStepService.getProductionStepsByGarmentUnit(garmentUnitId);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/estado/{estado}")
    public ResponseEntity<List<ProductionStepResponse>> getProductionStepsByEstado(
            @PathVariable String estado
    ) {
        List<ProductionStepResponse> response = productionStepService.getProductionStepsByEstado(estado);
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/{id}")
    public ResponseEntity<ProductionStepResponse> updateProductionStep(
            @PathVariable Long id,
            @RequestBody ProductionStepUpdateRequest request
    ) {
        ProductionStepResponse response = productionStepService.updateProductionStep(id, request);
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/{id}/complete")
    public ResponseEntity<ProductionStepResponse> completeProductionStep(
            @PathVariable Long id,
            @RequestBody ProductionStepUpdateRequest request
    ) {
        ProductionStepResponse response = productionStepService.completeProductionStep(id, request);
        return ResponseEntity.ok(response);
    }
}