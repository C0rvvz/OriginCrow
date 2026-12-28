package com.origincrow.garmentservice.controller;

import com.origincrow.garmentservice.dto.GarmentUnitRequest;
import com.origincrow.garmentservice.dto.GarmentUnitResponse;
import com.origincrow.garmentservice.service.interfaces.GarmentUnitService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.origincrow.garmentservice.dto.GarmentUnitUpdateRequest;
import com.origincrow.garmentservice.dto.SaleTransitionRequest;

import java.util.List;

@RestController
@RequestMapping("/api/garment-units")
@RequiredArgsConstructor
public class GarmentUnitController {

    private final GarmentUnitService garmentUnitService;

    @PostMapping
    public ResponseEntity<GarmentUnitResponse> createGarmentUnit(@Valid @RequestBody GarmentUnitRequest request) {
        GarmentUnitResponse response = garmentUnitService.createGarmentUnit(request);
        return ResponseEntity.ok(response);
    }

    @GetMapping
    public ResponseEntity<List<GarmentUnitResponse>> getAllGarmentUnits() {
        List<GarmentUnitResponse> response = garmentUnitService.getAllGarmentUnits();
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<GarmentUnitResponse> getGarmentUnitById(@PathVariable Long id) {
        GarmentUnitResponse response = garmentUnitService.getGarmentUnitById(id);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/product/{productId}")
    public ResponseEntity<List<GarmentUnitResponse>> getGarmentUnitsByProduct(@PathVariable Long productId) {
        List<GarmentUnitResponse> response = garmentUnitService.getGarmentUnitsByProduct(productId);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/collection/{collectionId}")
    public ResponseEntity<List<GarmentUnitResponse>> getGarmentUnitsByCollection(@PathVariable Long collectionId) {
        List<GarmentUnitResponse> response = garmentUnitService.getGarmentUnitsByCollection(collectionId);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/design/{designId}")
    public ResponseEntity<List<GarmentUnitResponse>> getGarmentUnitsByDesign(@PathVariable Long designId) {
        List<GarmentUnitResponse> response = garmentUnitService.getGarmentUnitsByDesign(designId);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/estado-comercial/{estadoComercial}")
    public ResponseEntity<List<GarmentUnitResponse>> getGarmentUnitsByEstadoComercial(@PathVariable String estadoComercial) {
        List<GarmentUnitResponse> response = garmentUnitService.getGarmentUnitsByEstadoComercial(estadoComercial);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/estado-produccion/{estadoProduccion}")
    public ResponseEntity<List<GarmentUnitResponse>> getGarmentUnitsByEstadoProduccion(@PathVariable String estadoProduccion) {
        List<GarmentUnitResponse> response = garmentUnitService.getGarmentUnitsByEstadoProduccion(estadoProduccion);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/production-batch/{productionBatchId}")
    public ResponseEntity<List<GarmentUnitResponse>> getGarmentUnitsByProductionBatchId(
            @PathVariable Long productionBatchId
    ) {
        List<GarmentUnitResponse> response = garmentUnitService.getGarmentUnitsByProductionBatchId(productionBatchId);
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<GarmentUnitResponse> updateGarmentUnitStatus(
            @PathVariable Long id,
            @RequestBody GarmentUnitUpdateRequest request
    ) {
        GarmentUnitResponse response = garmentUnitService.updateGarmentUnitStatus(id, request);
        return ResponseEntity.ok(response);
    }

    /** Uso interno de sales-service. El API Gateway no expone esta ruta. */
    @PostMapping("/{id}/sell")
    public ResponseEntity<GarmentUnitResponse> markAsSold(
            @PathVariable Long id,
            @Valid @RequestBody SaleTransitionRequest request
    ) {
        return ResponseEntity.ok(garmentUnitService.markAsSold(id, request.canalVenta()));
    }

    /** Uso interno de sales-service para deshacer una venta que no se pudo registrar. */
    @PostMapping("/{id}/release-sale")
    public ResponseEntity<GarmentUnitResponse> releaseSale(
            @PathVariable Long id,
            @Valid @RequestBody SaleTransitionRequest request
    ) {
        return ResponseEntity.ok(garmentUnitService.releaseSale(id, request.canalVenta()));
    }

    /** Uso interno de sales-service: reserva la prenda para un pedido online. */
    @PostMapping("/{id}/reserve")
    public ResponseEntity<GarmentUnitResponse> reserve(@PathVariable Long id) {
        return ResponseEntity.ok(garmentUnitService.reserve(id));
    }

    /** Uso interno de sales-service: el pedido se pagó, la prenda reservada queda VENDIDA. */
    @PostMapping("/{id}/confirm-reservation")
    public ResponseEntity<GarmentUnitResponse> confirmReservation(@PathVariable Long id) {
        return ResponseEntity.ok(garmentUnitService.confirmReservation(id));
    }

    /** Uso interno de sales-service: el pedido se canceló o venció, la prenda vuelve a DISPONIBLE. */
    @PostMapping("/{id}/release-reservation")
    public ResponseEntity<GarmentUnitResponse> releaseReservation(@PathVariable Long id) {
        return ResponseEntity.ok(garmentUnitService.releaseReservation(id));
    }
}
