package com.origincrow.inventoryservice.service.impl;

import com.origincrow.inventoryservice.client.GarmentClient;
import com.origincrow.inventoryservice.client.GarmentStatusResponse;
import com.origincrow.inventoryservice.dto.InventoryMovementRequest;
import com.origincrow.inventoryservice.dto.InventoryMovementResponse;
import com.origincrow.inventoryservice.entity.InventoryMovement;
import com.origincrow.inventoryservice.exception.BusinessException;
import com.origincrow.inventoryservice.exception.ResourceNotFoundException;
import com.origincrow.inventoryservice.repository.InventoryMovementRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InventoryMovementServiceImplTest {

    @Mock
    private InventoryMovementRepository inventoryMovementRepository;

    @Mock
    private GarmentClient garmentClient;

    @InjectMocks
    private InventoryMovementServiceImpl inventoryMovementService;

    @Test
    @DisplayName("Debe crear un movimiento de inventario correctamente")
    void createInventoryMovementShouldSaveMovementCorrectly() {
        InventoryMovementRequest request = buildRequest();
        InventoryMovement savedMovement = buildMovement();

        when(garmentClient.getGarment(1L)).thenReturn(garment("APROBADA", "NO_DISPONIBLE", "BODEGA"));
        when(inventoryMovementRepository.save(any(InventoryMovement.class))).thenReturn(savedMovement);

        InventoryMovementResponse response = inventoryMovementService.createInventoryMovement(request);

        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo(1L);
        assertThat(response.getGarmentUnitId()).isEqualTo(1L);
        assertThat(response.getTipoMovimiento()).isEqualTo("TRASLADO");
        assertThat(response.getUbicacionOrigen()).isEqualTo("BODEGA");
        assertThat(response.getUbicacionDestino()).isEqualTo("TIENDA_FISICA");
        assertThat(response.getEstadoInventario()).isEqualTo("DISPONIBLE");
        assertThat(response.getResponsableId()).isEqualTo(1L);
        assertThat(response.getObservacion()).isEqualTo("Prenda trasladada a tienda física");
        assertThat(response.getFechaMovimiento()).isNotNull();

        verify(inventoryMovementRepository).save(any(InventoryMovement.class));
        verify(garmentClient).updateLocation(1L, "TIENDA_FISICA", "DISPONIBLE");
    }

    @Test
    @DisplayName("Debe listar todos los movimientos de inventario")
    void getAllInventoryMovementsShouldReturnMovements() {
        when(inventoryMovementRepository.findAll()).thenReturn(List.of(buildMovement()));

        List<InventoryMovementResponse> response = inventoryMovementService.getAllInventoryMovements();

        assertThat(response).hasSize(1);
        assertThat(response.get(0).getId()).isEqualTo(1L);
        assertThat(response.get(0).getEstadoInventario()).isEqualTo("DISPONIBLE");

        verify(inventoryMovementRepository).findAll();
    }

    @Test
    @DisplayName("Debe buscar un movimiento de inventario por ID")
    void getInventoryMovementByIdShouldReturnMovement() {
        when(inventoryMovementRepository.findById(1L)).thenReturn(Optional.of(buildMovement()));

        InventoryMovementResponse response = inventoryMovementService.getInventoryMovementById(1L);

        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo(1L);
        assertThat(response.getUbicacionDestino()).isEqualTo("TIENDA_FISICA");

        verify(inventoryMovementRepository).findById(1L);
    }

    @Test
    @DisplayName("Debe lanzar excepción cuando el movimiento de inventario no existe")
    void getInventoryMovementByIdShouldThrowExceptionWhenMovementDoesNotExist() {
        when(inventoryMovementRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> inventoryMovementService.getInventoryMovementById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Movimiento de inventario no encontrado");

        verify(inventoryMovementRepository).findById(99L);
    }

    @Test
    @DisplayName("Debe listar movimientos por garmentUnitId")
    void getInventoryMovementsByGarmentUnitShouldReturnMovements() {
        when(inventoryMovementRepository.findByGarmentUnitId(1L)).thenReturn(List.of(buildMovement()));

        List<InventoryMovementResponse> response =
                inventoryMovementService.getInventoryMovementsByGarmentUnit(1L);

        assertThat(response).hasSize(1);
        assertThat(response.get(0).getGarmentUnitId()).isEqualTo(1L);

        verify(inventoryMovementRepository).findByGarmentUnitId(1L);
    }

    @Test
    @DisplayName("Debe listar movimientos por tipo de movimiento")
    void getInventoryMovementsByTipoMovimientoShouldReturnMovements() {
        when(inventoryMovementRepository.findByTipoMovimiento("TRASLADO")).thenReturn(List.of(buildMovement()));

        List<InventoryMovementResponse> response =
                inventoryMovementService.getInventoryMovementsByTipoMovimiento("TRASLADO");

        assertThat(response).hasSize(1);
        assertThat(response.get(0).getTipoMovimiento()).isEqualTo("TRASLADO");

        verify(inventoryMovementRepository).findByTipoMovimiento("TRASLADO");
    }

    @Test
    @DisplayName("Debe listar movimientos por estado de inventario")
    void getInventoryMovementsByEstadoInventarioShouldReturnMovements() {
        when(inventoryMovementRepository.findByEstadoInventario("DISPONIBLE")).thenReturn(List.of(buildMovement()));

        List<InventoryMovementResponse> response =
                inventoryMovementService.getInventoryMovementsByEstadoInventario("DISPONIBLE");

        assertThat(response).hasSize(1);
        assertThat(response.get(0).getEstadoInventario()).isEqualTo("DISPONIBLE");

        verify(inventoryMovementRepository).findByEstadoInventario("DISPONIBLE");
    }

    @Test
    @DisplayName("Debe listar movimientos por ubicación destino")
    void getInventoryMovementsByUbicacionDestinoShouldReturnMovements() {
        when(inventoryMovementRepository.findByUbicacionDestino("TIENDA_FISICA")).thenReturn(List.of(buildMovement()));

        List<InventoryMovementResponse> response =
                inventoryMovementService.getInventoryMovementsByUbicacionDestino("TIENDA_FISICA");

        assertThat(response).hasSize(1);
        assertThat(response.get(0).getUbicacionDestino()).isEqualTo("TIENDA_FISICA");

        verify(inventoryMovementRepository).findByUbicacionDestino("TIENDA_FISICA");
    }

    private GarmentStatusResponse garment(String produccion, String comercial, String ubicacion) {
        return new GarmentStatusResponse(1L, produccion, comercial, ubicacion);
    }

    @Test
    @DisplayName("Usa la ubicación real de la prenda como origen si no se envía")
    void fillsOriginFromGarment() {
        InventoryMovementRequest request = buildRequest();
        request.setUbicacionOrigen(null);
        when(garmentClient.getGarment(1L)).thenReturn(garment("APROBADA", "NO_DISPONIBLE", "BODEGA"));
        when(inventoryMovementRepository.save(any(InventoryMovement.class))).thenAnswer(invocation -> invocation.getArgument(0));

        InventoryMovementResponse response = inventoryMovementService.createInventoryMovement(request);

        assertThat(response.getUbicacionOrigen()).isEqualTo("BODEGA");
    }

    @Test
    @DisplayName("Rechaza un origen que no coincide con la ubicación real")
    void rejectsWrongOrigin() {
        InventoryMovementRequest request = buildRequest();
        when(garmentClient.getGarment(1L)).thenReturn(garment("APROBADA", "NO_DISPONIBLE", "PRODUCCION"));

        assertThatThrownBy(() -> inventoryMovementService.createInventoryMovement(request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("La prenda está en PRODUCCION, no en BODEGA");

        verify(garmentClient, never()).updateLocation(anyLong(), anyString(), anyString());
    }

    @Test
    @DisplayName("No mueve prendas vendidas ni acepta estados desconocidos")
    void rejectsSoldGarmentsAndUnknownStates() {
        InventoryMovementRequest request = buildRequest();
        when(garmentClient.getGarment(1L)).thenReturn(garment("APROBADA", "VENDIDA", "CLIENTE"));

        assertThatThrownBy(() -> inventoryMovementService.createInventoryMovement(request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("ya fue vendida");

        InventoryMovementRequest badState = buildRequest();
        badState.setEstadoInventario("PERDIDA");
        when(garmentClient.getGarment(1L)).thenReturn(garment("APROBADA", "NO_DISPONIBLE", "BODEGA"));

        assertThatThrownBy(() -> inventoryMovementService.createInventoryMovement(badState))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Estado de inventario no válido");
    }

    @Test
    @DisplayName("No mueve prendas reservadas por un pedido online")
    void rejectsReservedGarments() {
        InventoryMovementRequest request = buildRequest();
        when(garmentClient.getGarment(1L)).thenReturn(garment("APROBADA", "RESERVADA", "BODEGA"));

        assertThatThrownBy(() -> inventoryMovementService.createInventoryMovement(request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("reservada por un pedido online");

        verify(garmentClient, never()).updateLocation(anyLong(), anyString(), anyString());
    }

    @Test
    @DisplayName("Rechaza un movimiento que no cambia nada")
    void rejectsNoOpMovement() {
        InventoryMovementRequest request = buildRequest();
        request.setUbicacionDestino("BODEGA");
        request.setEstadoInventario("NO_DISPONIBLE");
        when(garmentClient.getGarment(1L)).thenReturn(garment("APROBADA", "NO_DISPONIBLE", "BODEGA"));

        assertThatThrownBy(() -> inventoryMovementService.createInventoryMovement(request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("ya está en BODEGA");
    }

    @Test
    @DisplayName("Si garment-service rechaza el cambio, no se guarda el movimiento")
    void doesNotSaveWhenGarmentRejects() {
        InventoryMovementRequest request = buildRequest();
        when(garmentClient.getGarment(1L)).thenReturn(garment("EN_CALIDAD", "NO_DISPONIBLE", "BODEGA"));
        when(garmentClient.updateLocation(1L, "TIENDA_FISICA", "DISPONIBLE"))
                .thenThrow(new BusinessException("Solo una prenda aprobada por control de calidad puede estar disponible para la venta"));

        assertThatThrownBy(() -> inventoryMovementService.createInventoryMovement(request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("control de calidad");

        verify(inventoryMovementRepository, never()).save(any(InventoryMovement.class));
    }

    @Test
    @DisplayName("Si falla al guardar el movimiento, devuelve la prenda a su estado anterior")
    void restoresGarmentWhenSaveFails() {
        InventoryMovementRequest request = buildRequest();
        when(garmentClient.getGarment(1L)).thenReturn(garment("APROBADA", "NO_DISPONIBLE", "BODEGA"));
        when(inventoryMovementRepository.save(any(InventoryMovement.class))).thenThrow(new IllegalStateException("BD caída"));

        assertThatThrownBy(() -> inventoryMovementService.createInventoryMovement(request))
                .isInstanceOf(IllegalStateException.class);

        verify(garmentClient).updateLocation(1L, "BODEGA", "NO_DISPONIBLE");
    }

    private InventoryMovementRequest buildRequest() {
        InventoryMovementRequest request = new InventoryMovementRequest();
        request.setGarmentUnitId(1L);
        request.setTipoMovimiento("TRASLADO");
        request.setUbicacionOrigen("BODEGA");
        request.setUbicacionDestino("TIENDA_FISICA");
        request.setEstadoInventario("DISPONIBLE");
        request.setResponsableId(1L);
        request.setObservacion("Prenda trasladada a tienda física");
        return request;
    }

    private InventoryMovement buildMovement() {
        InventoryMovement movement = new InventoryMovement();
        movement.setId(1L);
        movement.setGarmentUnitId(1L);
        movement.setTipoMovimiento("TRASLADO");
        movement.setUbicacionOrigen("BODEGA");
        movement.setUbicacionDestino("TIENDA_FISICA");
        movement.setEstadoInventario("DISPONIBLE");
        movement.setResponsableId(1L);
        movement.setObservacion("Prenda trasladada a tienda física");
        movement.setFechaMovimiento(LocalDateTime.now());
        return movement;
    }
}