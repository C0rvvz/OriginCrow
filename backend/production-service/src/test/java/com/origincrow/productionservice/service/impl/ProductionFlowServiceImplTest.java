package com.origincrow.productionservice.service.impl;

import com.origincrow.productionservice.client.GarmentStatusClient;
import com.origincrow.productionservice.client.GarmentStatusResponse;
import com.origincrow.productionservice.dto.FinishProductionResponse;
import com.origincrow.productionservice.entity.ProductionStep;
import com.origincrow.productionservice.exception.BusinessException;
import com.origincrow.productionservice.repository.ProductionStepRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductionFlowServiceImplTest {

    @Mock
    private ProductionStepRepository productionStepRepository;

    @Mock
    private GarmentStatusClient garmentStatusClient;

    @InjectMocks
    private ProductionFlowServiceImpl productionFlowService;

    private ProductionStep step(String nombre, String estado, Boolean obligatorio) {
        ProductionStep step = new ProductionStep();
        step.setGarmentUnitId(7L);
        step.setNombrePaso(nombre);
        step.setEstado(estado);
        step.setObligatorio(obligatorio);
        return step;
    }

    private GarmentStatusResponse garment(String estadoProduccion) {
        return new GarmentStatusResponse(7L, estadoProduccion, "NO_DISPONIBLE", "PRODUCCION");
    }

    @Test
    @DisplayName("Sin pasos registrados no se puede finalizar")
    void failsWithoutSteps() {
        when(productionStepRepository.findByGarmentUnitId(7L)).thenReturn(List.of());

        assertThatThrownBy(() -> productionFlowService.finishProduction(7L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("no tiene pasos");
    }

    @Test
    @DisplayName("Si falta un paso obligatorio, lo nombra y no cambia la prenda")
    void failsWhenRequiredStepIsPending() {
        when(productionStepRepository.findByGarmentUnitId(7L)).thenReturn(List.of(
                step("CORTE", "COMPLETADO", true),
                step("ESTAMPADO", "PENDIENTE", null),
                step("EMPAQUE_REGALO", "PENDIENTE", false)
        ));

        assertThatThrownBy(() -> productionFlowService.finishProduction(7L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("ESTAMPADO")
                .hasMessageNotContaining("EMPAQUE_REGALO");

        verify(garmentStatusClient, never()).updateProductionStatus(anyLong(), anyString());
    }

    @Test
    @DisplayName("Una prenda recién creada pasa a producción y luego a calidad")
    void moves_created_garment_to_quality() {
        when(productionStepRepository.findByGarmentUnitId(7L)).thenReturn(List.of(
                step("CORTE", "COMPLETADO", true),
                step("EMPAQUE_REGALO", "PENDIENTE", false)
        ));
        when(garmentStatusClient.getGarment(7L)).thenReturn(garment("CREADA"));
        when(garmentStatusClient.updateProductionStatus(7L, "EN_PRODUCCION")).thenReturn(garment("EN_PRODUCCION"));
        when(garmentStatusClient.updateProductionStatus(7L, "EN_CALIDAD")).thenReturn(garment("EN_CALIDAD"));

        FinishProductionResponse response = productionFlowService.finishProduction(7L);

        assertThat(response.estadoProduccion()).isEqualTo("EN_CALIDAD");
        assertThat(response.pasosCompletados()).isEqualTo(1);
        assertThat(response.pasosTotales()).isEqualTo(2);

        var order = inOrder(garmentStatusClient);
        order.verify(garmentStatusClient).updateProductionStatus(7L, "EN_PRODUCCION");
        order.verify(garmentStatusClient).updateProductionStatus(7L, "EN_CALIDAD");
    }

    @Test
    @DisplayName("Una prenda en producción pasa directo a calidad")
    void moves_in_production_garment_to_quality() {
        when(productionStepRepository.findByGarmentUnitId(7L)).thenReturn(List.of(step("CORTE", "COMPLETADO", true)));
        when(garmentStatusClient.getGarment(7L)).thenReturn(garment("EN_PRODUCCION"));
        when(garmentStatusClient.updateProductionStatus(7L, "EN_CALIDAD")).thenReturn(garment("EN_CALIDAD"));

        productionFlowService.finishProduction(7L);

        verify(garmentStatusClient, never()).updateProductionStatus(7L, "EN_PRODUCCION");
    }

    @Test
    @DisplayName("No finaliza una prenda que ya está en calidad o aprobada")
    void failsWhenAlreadyFinished() {
        when(productionStepRepository.findByGarmentUnitId(7L)).thenReturn(List.of(step("CORTE", "COMPLETADO", true)));
        when(garmentStatusClient.getGarment(7L)).thenReturn(garment("APROBADA"));

        assertThatThrownBy(() -> productionFlowService.finishProduction(7L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("ya terminó producción");
    }
}
