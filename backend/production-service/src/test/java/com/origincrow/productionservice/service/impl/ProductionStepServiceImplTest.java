package com.origincrow.productionservice.service.impl;

import com.origincrow.productionservice.dto.ProductionStepRequest;
import com.origincrow.productionservice.dto.ProductionStepResponse;
import com.origincrow.productionservice.dto.ProductionStepUpdateRequest;
import com.origincrow.productionservice.entity.ProductionStep;
import com.origincrow.productionservice.exception.BusinessException;
import com.origincrow.productionservice.exception.ResourceNotFoundException;
import com.origincrow.productionservice.repository.ProductionStepRepository;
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
class ProductionStepServiceImplTest {

    @Mock
    private ProductionStepRepository productionStepRepository;

    @InjectMocks
    private ProductionStepServiceImpl productionStepService;

    @Test
    @DisplayName("Debe crear un paso de producción correctamente")
    void createProductionStepShouldSaveStepCorrectly() {
        ProductionStepRequest request = buildRequest();
        ProductionStep savedStep = buildStep();

        when(productionStepRepository.findByGarmentUnitIdAndNombrePaso(1L, "ESTAMPADO"))
                .thenReturn(Optional.empty());

        when(productionStepRepository.save(any(ProductionStep.class)))
                .thenReturn(savedStep);

        ProductionStepResponse response = productionStepService.createProductionStep(request);

        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo(1L);
        assertThat(response.getGarmentUnitId()).isEqualTo(1L);
        assertThat(response.getNombrePaso()).isEqualTo("ESTAMPADO");
        assertThat(response.getEstado()).isEqualTo("PENDIENTE");
        assertThat(response.getObservacion()).isEqualTo("Paso inicial de estampado");
        assertThat(response.getResponsableId()).isEqualTo(1L);
        assertThat(response.getFechaCreacion()).isNotNull();
        assertThat(response.getFechaCompletado()).isNull();

        verify(productionStepRepository).findByGarmentUnitIdAndNombrePaso(1L, "ESTAMPADO");
        verify(productionStepRepository).save(any(ProductionStep.class));
    }

    @Test
    @DisplayName("No debe crear un paso duplicado para la misma prenda")
    void createProductionStepShouldThrowBusinessExceptionWhenStepAlreadyExists() {
        ProductionStepRequest request = buildRequest();

        when(productionStepRepository.findByGarmentUnitIdAndNombrePaso(1L, "ESTAMPADO"))
                .thenReturn(Optional.of(buildStep()));

        assertThatThrownBy(() -> productionStepService.createProductionStep(request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("La prenda ya tiene registrado ese paso de producción");

        verify(productionStepRepository).findByGarmentUnitIdAndNombrePaso(1L, "ESTAMPADO");
    }

    @Test
    @DisplayName("Debe listar todos los pasos de producción")
    void getAllProductionStepsShouldReturnSteps() {
        when(productionStepRepository.findAll()).thenReturn(List.of(buildStep()));

        List<ProductionStepResponse> response = productionStepService.getAllProductionSteps();

        assertThat(response).hasSize(1);
        assertThat(response.get(0).getId()).isEqualTo(1L);
        assertThat(response.get(0).getNombrePaso()).isEqualTo("ESTAMPADO");

        verify(productionStepRepository).findAll();
    }

    @Test
    @DisplayName("Debe buscar un paso de producción por ID")
    void getProductionStepByIdShouldReturnStep() {
        when(productionStepRepository.findById(1L)).thenReturn(Optional.of(buildStep()));

        ProductionStepResponse response = productionStepService.getProductionStepById(1L);

        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo(1L);
        assertThat(response.getEstado()).isEqualTo("PENDIENTE");

        verify(productionStepRepository).findById(1L);
    }

    @Test
    @DisplayName("Debe lanzar excepción cuando el paso de producción no existe")
    void getProductionStepByIdShouldThrowExceptionWhenStepDoesNotExist() {
        when(productionStepRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productionStepService.getProductionStepById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Paso de producción no encontrado");

        verify(productionStepRepository).findById(99L);
    }

    @Test
    @DisplayName("Debe listar pasos por garmentUnitId")
    void getProductionStepsByGarmentUnitShouldReturnSteps() {
        when(productionStepRepository.findByGarmentUnitId(1L)).thenReturn(List.of(buildStep()));

        List<ProductionStepResponse> response =
                productionStepService.getProductionStepsByGarmentUnit(1L);

        assertThat(response).hasSize(1);
        assertThat(response.get(0).getGarmentUnitId()).isEqualTo(1L);

        verify(productionStepRepository).findByGarmentUnitId(1L);
    }

    @Test
    @DisplayName("Debe listar pasos por estado")
    void getProductionStepsByEstadoShouldReturnSteps() {
        when(productionStepRepository.findByEstado("PENDIENTE")).thenReturn(List.of(buildStep()));

        List<ProductionStepResponse> response =
                productionStepService.getProductionStepsByEstado("PENDIENTE");

        assertThat(response).hasSize(1);
        assertThat(response.get(0).getEstado()).isEqualTo("PENDIENTE");

        verify(productionStepRepository).findByEstado("PENDIENTE");
    }

    @Test
    @DisplayName("Debe actualizar un paso de producción")
    void updateProductionStepShouldUpdateStep() {
        ProductionStep existingStep = buildStep();
        ProductionStep updatedStep = buildStep();
        updatedStep.setEstado("EN_PROCESO");
        updatedStep.setObservacion("Estampado iniciado");
        updatedStep.setResponsableId(2L);

        ProductionStepUpdateRequest request = new ProductionStepUpdateRequest();
        request.setEstado("EN_PROCESO");
        request.setObservacion("Estampado iniciado");
        request.setResponsableId(2L);

        when(productionStepRepository.findById(1L)).thenReturn(Optional.of(existingStep));
        when(productionStepRepository.save(any(ProductionStep.class))).thenReturn(updatedStep);

        ProductionStepResponse response = productionStepService.updateProductionStep(1L, request);

        assertThat(response.getEstado()).isEqualTo("EN_PROCESO");
        assertThat(response.getObservacion()).isEqualTo("Estampado iniciado");
        assertThat(response.getResponsableId()).isEqualTo(2L);
        assertThat(response.getFechaCompletado()).isNull();

        verify(productionStepRepository).findById(1L);
        verify(productionStepRepository).save(any(ProductionStep.class));
    }

    @Test
    @DisplayName("Debe actualizar fechaCompletado cuando el estado cambia a COMPLETADO")
    void updateProductionStepShouldSetCompletedDateWhenStateIsCompleted() {
        ProductionStep existingStep = buildStep();

        ProductionStepUpdateRequest request = new ProductionStepUpdateRequest();
        request.setEstado("COMPLETADO");
        request.setObservacion("Paso completado");
        request.setResponsableId(2L);

        when(productionStepRepository.findById(1L)).thenReturn(Optional.of(existingStep));
        when(productionStepRepository.save(any(ProductionStep.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ProductionStepResponse response = productionStepService.updateProductionStep(1L, request);

        assertThat(response.getEstado()).isEqualTo("COMPLETADO");
        assertThat(response.getFechaCompletado()).isNotNull();

        verify(productionStepRepository).findById(1L);
        verify(productionStepRepository).save(any(ProductionStep.class));
    }

    @Test
    @DisplayName("Debe completar un paso de producción")
    void completeProductionStepShouldCompleteStep() {
        ProductionStep existingStep = buildStep();

        ProductionStepUpdateRequest request = new ProductionStepUpdateRequest();
        request.setObservacion("Estampado realizado correctamente");
        request.setResponsableId(2L);

        when(productionStepRepository.findById(1L)).thenReturn(Optional.of(existingStep));
        when(productionStepRepository.save(any(ProductionStep.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ProductionStepResponse response = productionStepService.completeProductionStep(1L, request);

        assertThat(response.getEstado()).isEqualTo("COMPLETADO");
        assertThat(response.getObservacion()).isEqualTo("Estampado realizado correctamente");
        assertThat(response.getResponsableId()).isEqualTo(2L);
        assertThat(response.getFechaCompletado()).isNotNull();

        verify(productionStepRepository).findById(1L);
        verify(productionStepRepository).save(any(ProductionStep.class));
    }

    private ProductionStepRequest buildRequest() {
        ProductionStepRequest request = new ProductionStepRequest();
        request.setGarmentUnitId(1L);
        request.setNombrePaso("ESTAMPADO");
        request.setObservacion("Paso inicial de estampado");
        request.setResponsableId(1L);
        return request;
    }

    private ProductionStep buildStep() {
        ProductionStep step = new ProductionStep();
        step.setId(1L);
        step.setGarmentUnitId(1L);
        step.setNombrePaso("ESTAMPADO");
        step.setEstado("PENDIENTE");
        step.setObservacion("Paso inicial de estampado");
        step.setResponsableId(1L);
        step.setFechaCreacion(LocalDateTime.now());
        step.setFechaCompletado(null);
        return step;
    }
}