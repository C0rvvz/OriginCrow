package com.origincrow.productionservice.controller;

import com.origincrow.productionservice.dto.ProductionBatchRequest;
import com.origincrow.productionservice.dto.ProductionBatchResponse;
import com.origincrow.productionservice.service.interfaces.ProductionBatchService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/production-batches")
@RequiredArgsConstructor
public class ProductionBatchController {

    private final ProductionBatchService productionBatchService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProductionBatchResponse createProductionBatch(@RequestBody ProductionBatchRequest request) {
        return productionBatchService.createProductionBatch(request);
    }

    @GetMapping
    public List<ProductionBatchResponse> getAllProductionBatches() {
        return productionBatchService.getAllProductionBatches();
    }

    @GetMapping("/{id}")
    public ProductionBatchResponse getProductionBatchById(@PathVariable Long id) {
        return productionBatchService.getProductionBatchById(id);
    }

    @GetMapping("/collection/{collectionId}")
    public List<ProductionBatchResponse> getProductionBatchesByCollectionId(@PathVariable Long collectionId) {
        return productionBatchService.getProductionBatchesByCollectionId(collectionId);
    }

    @GetMapping("/estado/{estado}")
    public List<ProductionBatchResponse> getProductionBatchesByEstado(@PathVariable String estado) {
        return productionBatchService.getProductionBatchesByEstado(estado);
    }
}