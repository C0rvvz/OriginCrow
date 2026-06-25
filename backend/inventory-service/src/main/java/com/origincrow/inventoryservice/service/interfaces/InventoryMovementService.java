package com.origincrow.inventoryservice.service.interfaces;

import com.origincrow.inventoryservice.dto.InventoryMovementRequest;
import com.origincrow.inventoryservice.dto.InventoryMovementResponse;

import java.util.List;

public interface InventoryMovementService {

    InventoryMovementResponse createInventoryMovement(InventoryMovementRequest request);

    List<InventoryMovementResponse> getAllInventoryMovements();

    InventoryMovementResponse getInventoryMovementById(Long id);

    List<InventoryMovementResponse> getInventoryMovementsByGarmentUnit(Long garmentUnitId);

    List<InventoryMovementResponse> getInventoryMovementsByTipoMovimiento(String tipoMovimiento);

    List<InventoryMovementResponse> getInventoryMovementsByEstadoInventario(String estadoInventario);

    List<InventoryMovementResponse> getInventoryMovementsByUbicacionDestino(String ubicacionDestino);
}