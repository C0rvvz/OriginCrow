package com.origincrow.inventoryservice.service.impl;

import com.origincrow.inventoryservice.dto.InventoryMovementRequest;
import com.origincrow.inventoryservice.dto.InventoryMovementResponse;
import com.origincrow.inventoryservice.entity.InventoryMovement;
import com.origincrow.inventoryservice.exception.ResourceNotFoundException;
import com.origincrow.inventoryservice.repository.InventoryMovementRepository;
import com.origincrow.inventoryservice.service.interfaces.InventoryMovementService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class InventoryMovementServiceImpl implements InventoryMovementService {

    private final InventoryMovementRepository inventoryMovementRepository;

    @Override
    public InventoryMovementResponse createInventoryMovement(InventoryMovementRequest request) {

        InventoryMovement movement = new InventoryMovement();

        movement.setGarmentUnitId(request.getGarmentUnitId());
        movement.setTipoMovimiento(request.getTipoMovimiento());
        movement.setUbicacionOrigen(request.getUbicacionOrigen());
        movement.setUbicacionDestino(request.getUbicacionDestino());
        movement.setEstadoInventario(request.getEstadoInventario());
        movement.setResponsableId(request.getResponsableId());
        movement.setObservacion(request.getObservacion());
        movement.setFechaMovimiento(LocalDateTime.now());

        InventoryMovement savedMovement = inventoryMovementRepository.save(movement);

        return mapToResponse(savedMovement);
    }

    @Override
    public List<InventoryMovementResponse> getAllInventoryMovements() {

        return inventoryMovementRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    public InventoryMovementResponse getInventoryMovementById(Long id) {

        InventoryMovement movement = inventoryMovementRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Movimiento de inventario no encontrado"));

        return mapToResponse(movement);
    }

    @Override
    public List<InventoryMovementResponse> getInventoryMovementsByGarmentUnit(Long garmentUnitId) {

        return inventoryMovementRepository.findByGarmentUnitId(garmentUnitId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    public List<InventoryMovementResponse> getInventoryMovementsByTipoMovimiento(String tipoMovimiento) {

        return inventoryMovementRepository.findByTipoMovimiento(tipoMovimiento)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    public List<InventoryMovementResponse> getInventoryMovementsByEstadoInventario(String estadoInventario) {

        return inventoryMovementRepository.findByEstadoInventario(estadoInventario)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    public List<InventoryMovementResponse> getInventoryMovementsByUbicacionDestino(String ubicacionDestino) {

        return inventoryMovementRepository.findByUbicacionDestino(ubicacionDestino)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    private InventoryMovementResponse mapToResponse(InventoryMovement movement) {

        return new InventoryMovementResponse(
                movement.getId(),
                movement.getGarmentUnitId(),
                movement.getTipoMovimiento(),
                movement.getUbicacionOrigen(),
                movement.getUbicacionDestino(),
                movement.getEstadoInventario(),
                movement.getResponsableId(),
                movement.getObservacion(),
                movement.getFechaMovimiento()
        );
    }
}