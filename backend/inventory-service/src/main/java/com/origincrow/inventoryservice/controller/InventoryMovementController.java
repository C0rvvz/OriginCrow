package com.origincrow.inventoryservice.controller;

import com.origincrow.inventoryservice.dto.InventoryMovementRequest;
import com.origincrow.inventoryservice.dto.InventoryMovementResponse;
import com.origincrow.inventoryservice.service.interfaces.InventoryMovementService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/inventory-movements")
@RequiredArgsConstructor
public class InventoryMovementController {

    private final InventoryMovementService inventoryMovementService;

    @PostMapping
    public ResponseEntity<InventoryMovementResponse> createInventoryMovement(
            @Valid @RequestBody InventoryMovementRequest request,
            @RequestHeader(value = "X-User-Id", required = false) Long usuarioId
    ) {
        // Si no se indica responsable, se usa el usuario autenticado que envía el API Gateway.
        if (request.getResponsableId() == null) {
            request.setResponsableId(usuarioId);
        }

        InventoryMovementResponse response = inventoryMovementService.createInventoryMovement(request);
        return ResponseEntity.ok(response);
    }

    @GetMapping
    public ResponseEntity<List<InventoryMovementResponse>> getAllInventoryMovements() {
        List<InventoryMovementResponse> response = inventoryMovementService.getAllInventoryMovements();
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<InventoryMovementResponse> getInventoryMovementById(@PathVariable Long id) {
        InventoryMovementResponse response = inventoryMovementService.getInventoryMovementById(id);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/garment-unit/{garmentUnitId}")
    public ResponseEntity<List<InventoryMovementResponse>> getInventoryMovementsByGarmentUnit(
            @PathVariable Long garmentUnitId
    ) {
        List<InventoryMovementResponse> response =
                inventoryMovementService.getInventoryMovementsByGarmentUnit(garmentUnitId);

        return ResponseEntity.ok(response);
    }

    @GetMapping("/tipo/{tipoMovimiento}")
    public ResponseEntity<List<InventoryMovementResponse>> getInventoryMovementsByTipoMovimiento(
            @PathVariable String tipoMovimiento
    ) {
        List<InventoryMovementResponse> response =
                inventoryMovementService.getInventoryMovementsByTipoMovimiento(tipoMovimiento);

        return ResponseEntity.ok(response);
    }

    @GetMapping("/estado/{estadoInventario}")
    public ResponseEntity<List<InventoryMovementResponse>> getInventoryMovementsByEstadoInventario(
            @PathVariable String estadoInventario
    ) {
        List<InventoryMovementResponse> response =
                inventoryMovementService.getInventoryMovementsByEstadoInventario(estadoInventario);

        return ResponseEntity.ok(response);
    }

    @GetMapping("/ubicacion/{ubicacionDestino}")
    public ResponseEntity<List<InventoryMovementResponse>> getInventoryMovementsByUbicacionDestino(
            @PathVariable String ubicacionDestino
    ) {
        List<InventoryMovementResponse> response =
                inventoryMovementService.getInventoryMovementsByUbicacionDestino(ubicacionDestino);

        return ResponseEntity.ok(response);
    }
}