package com.origincrow.garmentservice.service.impl;

import com.origincrow.garmentservice.dto.GarmentUnitRequest;
import com.origincrow.garmentservice.dto.GarmentUnitResponse;
import com.origincrow.garmentservice.dto.GarmentUnitUpdateRequest;
import com.origincrow.garmentservice.entity.GarmentUnit;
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