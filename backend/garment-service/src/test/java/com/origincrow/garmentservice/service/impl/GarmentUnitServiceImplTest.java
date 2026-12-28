package com.origincrow.garmentservice.service.impl;

import com.origincrow.garmentservice.dto.GarmentUnitRequest;
import com.origincrow.garmentservice.dto.GarmentUnitResponse;
import com.origincrow.garmentservice.dto.GarmentUnitUpdateRequest;
import com.origincrow.garmentservice.entity.GarmentUnit;
import com.origincrow.garmentservice.exception.BusinessException;
import com.origincrow.garmentservice.exception.ResourceNotFoundException;
import com.origincrow.garmentservice.repository.GarmentUnitRepository;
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
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GarmentUnitServiceImplTest {

    @Mock
    private GarmentUnitRepository garmentUnitRepository;

    @InjectMocks
    private GarmentUnitServiceImpl garmentUnitService;

    @Test
    @DisplayName("Debe crear una prenda individual correctamente")
    void createGarmentUnitShouldSaveGarmentUnitCorrectly() {
        GarmentUnitRequest request = buildRequest();

        when(garmentUnitRepository.save(any(GarmentUnit.class)))
                .thenAnswer(invocation -> {
                    GarmentUnit garmentUnit = invocation.getArgument(0);
                    garmentUnit.setId(1L);
                    return garmentUnit;
                });

        GarmentUnitResponse response = garmentUnitService.createGarmentUnit(request);

        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo(1L);
        assertThat(response.getProductId()).isEqualTo(1L);
        assertThat(response.getCollectionId()).isEqualTo(1L);
        assertThat(response.getDesignId()).isEqualTo(1L);
        assertThat(response.getNumeroEdicion()).isEqualTo(1);
        assertThat(response.getTalla()).isEqualTo("M");
        assertThat(response.getColor()).isEqualTo("Vinotinto");
        assertThat(response.getEstadoProduccion()).isEqualTo("CREADA");
        assertThat(response.getEstadoComercial()).isEqualTo("NO_DISPONIBLE");
        assertThat(response.getUbicacionActual()).isEqualTo("BODEGA");
        assertThat(response.getFechaCreacion()).isNotNull();
        assertThat(response.getFechaActualizacion()).isNotNull();

        verify(garmentUnitRepository).save(any(GarmentUnit.class));
    }

    @Test
    @DisplayName("Debe listar todas las prendas")
    void getAllGarmentUnitsShouldReturnGarmentUnits() {
        when(garmentUnitRepository.findAll()).thenReturn(List.of(buildGarmentUnit()));

        List<GarmentUnitResponse> response = garmentUnitService.getAllGarmentUnits();

        assertThat(response).hasSize(1);
        assertThat(response.get(0).getId()).isEqualTo(1L);
        assertThat(response.get(0).getEstadoProduccion()).isEqualTo("CREADA");

        verify(garmentUnitRepository).findAll();
    }

    @Test
    @DisplayName("Debe buscar una prenda por ID")
    void getGarmentUnitByIdShouldReturnGarmentUnit() {
        when(garmentUnitRepository.findById(1L)).thenReturn(Optional.of(buildGarmentUnit()));

        GarmentUnitResponse response = garmentUnitService.getGarmentUnitById(1L);

        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo(1L);
        assertThat(response.getTalla()).isEqualTo("M");

        verify(garmentUnitRepository).findById(1L);
    }

    @Test
    @DisplayName("Debe lanzar excepción cuando la prenda no existe")
    void getGarmentUnitByIdShouldThrowExceptionWhenGarmentUnitDoesNotExist() {
        when(garmentUnitRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> garmentUnitService.getGarmentUnitById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Prenda no encontrada");

        verify(garmentUnitRepository).findById(99L);
    }

    @Test
    @DisplayName("Debe listar prendas por producto")
    void getGarmentUnitsByProductShouldReturnGarmentUnits() {
        when(garmentUnitRepository.findByProductId(1L)).thenReturn(List.of(buildGarmentUnit()));

        List<GarmentUnitResponse> response = garmentUnitService.getGarmentUnitsByProduct(1L);

        assertThat(response).hasSize(1);
        assertThat(response.get(0).getProductId()).isEqualTo(1L);

        verify(garmentUnitRepository).findByProductId(1L);
    }

    @Test
    @DisplayName("Debe listar prendas por colección")
    void getGarmentUnitsByCollectionShouldReturnGarmentUnits() {
        when(garmentUnitRepository.findByCollectionId(1L)).thenReturn(List.of(buildGarmentUnit()));

        List<GarmentUnitResponse> response = garmentUnitService.getGarmentUnitsByCollection(1L);

        assertThat(response).hasSize(1);
        assertThat(response.get(0).getCollectionId()).isEqualTo(1L);

        verify(garmentUnitRepository).findByCollectionId(1L);
    }

    @Test
    @DisplayName("Debe listar prendas por diseño")
    void getGarmentUnitsByDesignShouldReturnGarmentUnits() {
        when(garmentUnitRepository.findByDesignId(1L)).thenReturn(List.of(buildGarmentUnit()));

        List<GarmentUnitResponse> response = garmentUnitService.getGarmentUnitsByDesign(1L);

        assertThat(response).hasSize(1);
        assertThat(response.get(0).getDesignId()).isEqualTo(1L);

        verify(garmentUnitRepository).findByDesignId(1L);
    }

    @Test
    @DisplayName("Debe listar prendas por estado comercial")
    void getGarmentUnitsByEstadoComercialShouldReturnGarmentUnits() {
        when(garmentUnitRepository.findByEstadoComercial("NO_DISPONIBLE"))
                .thenReturn(List.of(buildGarmentUnit()));

        List<GarmentUnitResponse> response =
                garmentUnitService.getGarmentUnitsByEstadoComercial("NO_DISPONIBLE");

        assertThat(response).hasSize(1);
        assertThat(response.get(0).getEstadoComercial()).isEqualTo("NO_DISPONIBLE");

        verify(garmentUnitRepository).findByEstadoComercial("NO_DISPONIBLE");
    }

    @Test
    @DisplayName("Debe listar prendas por estado de producción")
    void getGarmentUnitsByEstadoProduccionShouldReturnGarmentUnits() {
        when(garmentUnitRepository.findByEstadoProduccion("CREADA"))
                .thenReturn(List.of(buildGarmentUnit()));

        List<GarmentUnitResponse> response =
                garmentUnitService.getGarmentUnitsByEstadoProduccion("CREADA");

        assertThat(response).hasSize(1);
        assertThat(response.get(0).getEstadoProduccion()).isEqualTo("CREADA");

        verify(garmentUnitRepository).findByEstadoProduccion("CREADA");
    }

    @Test
    @DisplayName("Debe actualizar el estado de una prenda")
    void updateGarmentUnitStatusShouldUpdateStatus() {
        GarmentUnit existingGarmentUnit = buildGarmentUnit();
        existingGarmentUnit.setEstadoProduccion("EN_CALIDAD");

        GarmentUnitUpdateRequest request = new GarmentUnitUpdateRequest();
        request.setEstadoProduccion("APROBADA");
        request.setEstadoComercial("DISPONIBLE");
        request.setUbicacionActual("TIENDA_FISICA");

        when(garmentUnitRepository.findById(1L)).thenReturn(Optional.of(existingGarmentUnit));
        when(garmentUnitRepository.save(any(GarmentUnit.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        GarmentUnitResponse response = garmentUnitService.updateGarmentUnitStatus(1L, request);

        assertThat(response.getEstadoProduccion()).isEqualTo("APROBADA");
        assertThat(response.getEstadoComercial()).isEqualTo("DISPONIBLE");
        assertThat(response.getUbicacionActual()).isEqualTo("TIENDA_FISICA");
        assertThat(response.getFechaActualizacion()).isNotNull();

        verify(garmentUnitRepository).findById(1L);
        verify(garmentUnitRepository).save(any(GarmentUnit.class));
    }

    @Test
    @DisplayName("Debe lanzar excepción al actualizar una prenda inexistente")
    void updateGarmentUnitStatusShouldThrowExceptionWhenGarmentUnitDoesNotExist() {
        GarmentUnitUpdateRequest request = new GarmentUnitUpdateRequest();
        request.setEstadoProduccion("APROBADA");

        when(garmentUnitRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> garmentUnitService.updateGarmentUnitStatus(99L, request))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Prenda no encontrada");

        verify(garmentUnitRepository).findById(99L);
    }

    @Test
    @DisplayName("No permite poner a la venta una prenda sin control de calidad")
    void updateGarmentUnitStatusShouldRejectInvalidTransition() {
        GarmentUnitUpdateRequest request = new GarmentUnitUpdateRequest();
        request.setEstadoComercial("DISPONIBLE");

        when(garmentUnitRepository.findById(1L)).thenReturn(Optional.of(buildGarmentUnit()));

        assertThatThrownBy(() -> garmentUnitService.updateGarmentUnitStatus(1L, request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("control de calidad");

        verify(garmentUnitRepository, never()).save(any(GarmentUnit.class));
    }

    @Test
    @DisplayName("Rechaza una ubicación inicial desconocida")
    void createGarmentUnitShouldRejectUnknownLocation() {
        GarmentUnitRequest request = buildRequest();
        request.setUbicacionActual("CASA");

        assertThatThrownBy(() -> garmentUnitService.createGarmentUnit(request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Ubicación no válida");
    }

    @Test
    @DisplayName("Venta en tienda física: marca VENDIDA y deja la prenda con el cliente")
    void markAsSoldInStoreShouldSellAndMoveToCustomer() {
        GarmentUnit available = buildGarmentUnit();
        available.setEstadoProduccion("APROBADA");
        available.setEstadoComercial("DISPONIBLE");
        available.setUbicacionActual("TIENDA_FISICA");

        GarmentUnit sold = buildGarmentUnit();
        sold.setEstadoProduccion("APROBADA");
        sold.setEstadoComercial("VENDIDA");
        sold.setUbicacionActual("TIENDA_FISICA");

        when(garmentUnitRepository.findById(1L)).thenReturn(Optional.of(available), Optional.of(sold));
        when(garmentUnitRepository.markAsSoldIfAvailable(eq(1L), eq(List.of("TIENDA_FISICA")), any(LocalDateTime.class)))
                .thenReturn(1);
        when(garmentUnitRepository.save(any(GarmentUnit.class))).thenAnswer(invocation -> invocation.getArgument(0));

        GarmentUnitResponse response = garmentUnitService.markAsSold(1L, "tienda_fisica");

        assertThat(response.getEstadoComercial()).isEqualTo("VENDIDA");
        assertThat(response.getUbicacionActual()).isEqualTo("CLIENTE");
    }

    @Test
    @DisplayName("No permite vender dos veces la misma prenda")
    void markAsSoldShouldFailWhenAlreadySold() {
        GarmentUnit sold = buildGarmentUnit();
        sold.setEstadoComercial("VENDIDA");

        when(garmentUnitRepository.findById(1L)).thenReturn(Optional.of(sold));
        when(garmentUnitRepository.markAsSoldIfAvailable(eq(1L), anyList(), any(LocalDateTime.class)))
                .thenReturn(0);

        assertThatThrownBy(() -> garmentUnitService.markAsSold(1L, "TIENDA_FISICA"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("ya fue vendida");
    }

    @Test
    @DisplayName("Explica por qué no se puede vender una prenda que está en otra ubicación")
    void markAsSoldShouldExplainWrongLocation() {
        GarmentUnit inWarehouse = buildGarmentUnit();
        inWarehouse.setEstadoProduccion("APROBADA");
        inWarehouse.setEstadoComercial("DISPONIBLE");
        inWarehouse.setUbicacionActual("BODEGA");

        when(garmentUnitRepository.findById(1L)).thenReturn(Optional.of(inWarehouse));
        when(garmentUnitRepository.markAsSoldIfAvailable(eq(1L), anyList(), any(LocalDateTime.class)))
                .thenReturn(0);

        assertThatThrownBy(() -> garmentUnitService.markAsSold(1L, "TIENDA_FISICA"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("debe estar en TIENDA_FISICA");

        assertThatThrownBy(() -> garmentUnitService.markAsSold(1L, "TRUEQUE"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Canal de venta no válido");
    }

    @Test
    @DisplayName("Liberar una venta devuelve la prenda a disponible en la tienda")
    void releaseSaleShouldRestoreAvailability() {
        GarmentUnit sold = buildGarmentUnit();
        sold.setEstadoProduccion("APROBADA");
        sold.setEstadoComercial("VENDIDA");
        sold.setUbicacionActual("CLIENTE");

        when(garmentUnitRepository.findById(1L)).thenReturn(Optional.of(sold));
        when(garmentUnitRepository.save(any(GarmentUnit.class))).thenAnswer(invocation -> invocation.getArgument(0));

        GarmentUnitResponse response = garmentUnitService.releaseSale(1L, "TIENDA_FISICA");

        assertThat(response.getEstadoComercial()).isEqualTo("DISPONIBLE");
        assertThat(response.getUbicacionActual()).isEqualTo("TIENDA_FISICA");

        GarmentUnit notSold = buildGarmentUnit();
        when(garmentUnitRepository.findById(2L)).thenReturn(Optional.of(notSold));

        assertThatThrownBy(() -> garmentUnitService.releaseSale(2L, "TIENDA_FISICA"))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    @DisplayName("Reservar para la tienda online: DISPONIBLE en bodega pasa a RESERVADA")
    void reserveShouldReserveAvailableGarmentInWarehouse() {
        GarmentUnit available = availableIn("BODEGA");
        GarmentUnit reserved = availableIn("BODEGA");
        reserved.setEstadoComercial("RESERVADA");

        when(garmentUnitRepository.findById(1L)).thenReturn(Optional.of(available), Optional.of(reserved));
        when(garmentUnitRepository.changeCommercialStateIf(eq(1L), eq("DISPONIBLE"), eq("RESERVADA"),
                eq(List.of("BODEGA", "VENTA_ONLINE")), any(LocalDateTime.class))).thenReturn(1);

        GarmentUnitResponse response = garmentUnitService.reserve(1L);

        assertThat(response.getEstadoComercial()).isEqualTo("RESERVADA");
        assertThat(response.getProductId()).isEqualTo(1L);
    }

    @Test
    @DisplayName("Reservar explica el motivo cuando la prenda no se puede reservar")
    void reserveShouldExplainWhyItFails() {
        when(garmentUnitRepository.changeCommercialStateIf(any(), any(), any(), anyList(), any(LocalDateTime.class)))
                .thenReturn(0);

        GarmentUnit alreadyReserved = availableIn("BODEGA");
        alreadyReserved.setEstadoComercial("RESERVADA");
        when(garmentUnitRepository.findById(1L)).thenReturn(Optional.of(alreadyReserved));
        assertThatThrownBy(() -> garmentUnitService.reserve(1L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("ya está reservada");

        GarmentUnit sold = availableIn("CLIENTE");
        sold.setEstadoComercial("VENDIDA");
        when(garmentUnitRepository.findById(2L)).thenReturn(Optional.of(sold));
        assertThatThrownBy(() -> garmentUnitService.reserve(2L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("ya fue vendida");

        GarmentUnit inStore = availableIn("TIENDA_FISICA");
        when(garmentUnitRepository.findById(3L)).thenReturn(Optional.of(inStore));
        assertThatThrownBy(() -> garmentUnitService.reserve(3L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("BODEGA o VENTA_ONLINE");

        GarmentUnit notAvailable = buildGarmentUnit();
        when(garmentUnitRepository.findById(4L)).thenReturn(Optional.of(notAvailable));
        assertThatThrownBy(() -> garmentUnitService.reserve(4L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("NO_DISPONIBLE");

        when(garmentUnitRepository.findById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> garmentUnitService.reserve(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("Confirmar una reserva deja la prenda VENDIDA y liberarla la deja DISPONIBLE")
    void confirmAndReleaseReservation() {
        GarmentUnit reserved = availableIn("BODEGA");
        reserved.setEstadoComercial("RESERVADA");
        GarmentUnit sold = availableIn("BODEGA");
        sold.setEstadoComercial("VENDIDA");
        GarmentUnit available = availableIn("BODEGA");

        when(garmentUnitRepository.findById(1L)).thenReturn(Optional.of(reserved), Optional.of(sold));
        when(garmentUnitRepository.changeCommercialStateIf(eq(1L), eq("RESERVADA"), eq("VENDIDA"),
                anyCollection(), any(LocalDateTime.class))).thenReturn(1);
        assertThat(garmentUnitService.confirmReservation(1L).getEstadoComercial()).isEqualTo("VENDIDA");

        when(garmentUnitRepository.findById(2L)).thenReturn(Optional.of(reserved), Optional.of(available));
        when(garmentUnitRepository.changeCommercialStateIf(eq(2L), eq("RESERVADA"), eq("DISPONIBLE"),
                anyCollection(), any(LocalDateTime.class))).thenReturn(1);
        assertThat(garmentUnitService.releaseReservation(2L).getEstadoComercial()).isEqualTo("DISPONIBLE");
    }

    @Test
    @DisplayName("No confirma ni libera una prenda que no está reservada")
    void confirmShouldFailWhenNotReserved() {
        GarmentUnit available = availableIn("BODEGA");

        when(garmentUnitRepository.findById(1L)).thenReturn(Optional.of(available));
        when(garmentUnitRepository.changeCommercialStateIf(eq(1L), eq("RESERVADA"), any(),
                anyCollection(), any(LocalDateTime.class))).thenReturn(0);

        assertThatThrownBy(() -> garmentUnitService.confirmReservation(1L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("no está reservada");
        assertThatThrownBy(() -> garmentUnitService.releaseReservation(1L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("no está reservada");
    }

    private GarmentUnit availableIn(String ubicacion) {
        GarmentUnit garmentUnit = buildGarmentUnit();
        garmentUnit.setEstadoProduccion("APROBADA");
        garmentUnit.setEstadoComercial("DISPONIBLE");
        garmentUnit.setUbicacionActual(ubicacion);
        return garmentUnit;
    }

    private GarmentUnitRequest buildRequest() {
        GarmentUnitRequest request = new GarmentUnitRequest();
        request.setProductId(1L);
        request.setCollectionId(1L);
        request.setDesignId(1L);
        request.setNumeroEdicion(1);
        request.setTalla("M");
        request.setColor("Vinotinto");
        request.setUbicacionActual("BODEGA");
        return request;
    }

    private GarmentUnit buildGarmentUnit() {
        GarmentUnit garmentUnit = new GarmentUnit();
        garmentUnit.setId(1L);
        garmentUnit.setProductId(1L);
        garmentUnit.setCollectionId(1L);
        garmentUnit.setDesignId(1L);
        garmentUnit.setNumeroEdicion(1);
        garmentUnit.setTalla("M");
        garmentUnit.setColor("Vinotinto");
        garmentUnit.setEstadoProduccion("CREADA");
        garmentUnit.setEstadoComercial("NO_DISPONIBLE");
        garmentUnit.setUbicacionActual("BODEGA");
        garmentUnit.setFechaCreacion(LocalDateTime.now());
        garmentUnit.setFechaActualizacion(LocalDateTime.now());
        return garmentUnit;
    }
}