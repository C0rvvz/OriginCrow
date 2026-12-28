package com.origincrow.inventoryservice.service.impl;

import com.origincrow.inventoryservice.client.GarmentClient;
import com.origincrow.inventoryservice.client.GarmentStatusResponse;
import com.origincrow.inventoryservice.dto.InventoryMovementRequest;
import com.origincrow.inventoryservice.dto.InventoryMovementResponse;
import com.origincrow.inventoryservice.entity.InventoryMovement;
import com.origincrow.inventoryservice.exception.BusinessException;
import com.origincrow.inventoryservice.exception.ResourceNotFoundException;
import com.origincrow.inventoryservice.repository.InventoryMovementRepository;
import com.origincrow.inventoryservice.service.interfaces.InventoryMovementService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class InventoryMovementServiceImpl implements InventoryMovementService {

    private static final Set<String> SOLD_STATES = Set.of("VENDIDA", "ENTREGADA");
    private static final Set<String> INVENTORY_STATES = Set.of("DISPONIBLE", "NO_DISPONIBLE");

    private final InventoryMovementRepository inventoryMovementRepository;
    private final GarmentClient garmentClient;

    @Override
    public InventoryMovementResponse createInventoryMovement(InventoryMovementRequest request) {

        GarmentStatusResponse garment = garmentClient.getGarment(request.getGarmentUnitId());

        if (SOLD_STATES.contains(garment.estadoComercial())) {
            throw new BusinessException("No se puede mover una prenda que ya fue vendida");
        }

        if ("RESERVADA".equals(garment.estadoComercial())) {
            throw new BusinessException("No se puede mover una prenda reservada por un pedido online");
        }

        String ubicacionActual = garment.ubicacionActual();
        String origen = isBlank(request.getUbicacionOrigen()) ? ubicacionActual : normalize(request.getUbicacionOrigen());
        String destino = normalize(request.getUbicacionDestino());
        String estado = normalize(request.getEstadoInventario());

        if (!origen.equals(ubicacionActual)) {
            throw new BusinessException("La prenda está en " + ubicacionActual + ", no en " + origen);
        }

        if (!INVENTORY_STATES.contains(estado)) {
            throw new BusinessException("Estado de inventario no válido: " + estado
                    + ". Use DISPONIBLE o NO_DISPONIBLE");
        }

        if (destino.equals(ubicacionActual) && estado.equals(garment.estadoComercial())) {
            throw new BusinessException("La prenda ya está en " + destino + " con estado " + estado);
        }

        // Primero se actualiza la prenda: si garment-service rechaza el cambio
        // (por ejemplo, poner disponible una prenda sin aprobar), no se registra el movimiento.
        garmentClient.updateLocation(request.getGarmentUnitId(), destino, estado);

        InventoryMovement movement = new InventoryMovement();

        movement.setGarmentUnitId(request.getGarmentUnitId());
        movement.setTipoMovimiento(normalize(request.getTipoMovimiento()));
        movement.setUbicacionOrigen(origen);
        movement.setUbicacionDestino(destino);
        movement.setEstadoInventario(estado);
        movement.setResponsableId(request.getResponsableId());
        movement.setObservacion(request.getObservacion());
        movement.setFechaMovimiento(LocalDateTime.now());

        try {
            InventoryMovement savedMovement = inventoryMovementRepository.save(movement);
            return mapToResponse(savedMovement);
        } catch (RuntimeException exception) {
            // Si no se pudo guardar el movimiento, se devuelve la prenda a como estaba.
            restoreGarment(request.getGarmentUnitId(), ubicacionActual, garment.estadoComercial());
            throw exception;
        }
    }

    private void restoreGarment(Long garmentUnitId, String ubicacion, String estadoComercial) {
        try {
            garmentClient.updateLocation(garmentUnitId, ubicacion, estadoComercial);
        } catch (RuntimeException restoreException) {
            log.error("No se pudo restaurar la prenda {} a {} / {}", garmentUnitId, ubicacion, estadoComercial,
                    restoreException);
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toUpperCase(Locale.ROOT);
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