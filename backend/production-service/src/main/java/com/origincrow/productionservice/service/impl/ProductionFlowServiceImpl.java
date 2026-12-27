package com.origincrow.productionservice.service.impl;

import com.origincrow.productionservice.client.GarmentStatusClient;
import com.origincrow.productionservice.client.GarmentStatusResponse;
import com.origincrow.productionservice.dto.FinishProductionResponse;
import com.origincrow.productionservice.entity.ProductionStep;
import com.origincrow.productionservice.exception.BusinessException;
import com.origincrow.productionservice.repository.ProductionStepRepository;
import com.origincrow.productionservice.service.interfaces.ProductionFlowService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Finaliza la producción de una prenda (HU14): solo si todos los pasos obligatorios
 * del checklist están completados, la prenda pasa a control de calidad.
 */
@Service
@RequiredArgsConstructor
public class ProductionFlowServiceImpl implements ProductionFlowService {

    static final String PASO_COMPLETADO = "COMPLETADO";
    static final String CREADA = "CREADA";
    static final String EN_PRODUCCION = "EN_PRODUCCION";
    static final String EN_CALIDAD = "EN_CALIDAD";
    static final String RECHAZADA = "RECHAZADA";

    private static final Set<String> PUEDEN_INICIAR_PRODUCCION = Set.of(CREADA, RECHAZADA);

    private final ProductionStepRepository productionStepRepository;
    private final GarmentStatusClient garmentStatusClient;

    @Override
    public FinishProductionResponse finishProduction(Long garmentUnitId) {

        List<ProductionStep> steps = productionStepRepository.findByGarmentUnitId(garmentUnitId);

        if (steps.isEmpty()) {
            throw new BusinessException("La prenda no tiene pasos de producción registrados");
        }

        List<String> pendientes = steps.stream()
                .filter(ProductionStep::isRequired)
                .filter(step -> !PASO_COMPLETADO.equals(step.getEstado()))
                .map(ProductionStep::getNombrePaso)
                .toList();

        if (!pendientes.isEmpty()) {
            throw new BusinessException("Faltan pasos obligatorios por completar: "
                    + pendientes.stream().collect(Collectors.joining(", ")));
        }

        GarmentStatusResponse garment = garmentStatusClient.getGarment(garmentUnitId);
        String estadoActual = garment.estadoProduccion();

        if (PUEDEN_INICIAR_PRODUCCION.contains(estadoActual)) {
            garmentStatusClient.updateProductionStatus(garmentUnitId, EN_PRODUCCION);
        } else if (!EN_PRODUCCION.equals(estadoActual)) {
            throw new BusinessException("La prenda ya terminó producción (estado: " + estadoActual + ")");
        }

        GarmentStatusResponse updated = garmentStatusClient.updateProductionStatus(garmentUnitId, EN_CALIDAD);

        long completados = steps.stream()
                .filter(step -> PASO_COMPLETADO.equals(step.getEstado()))
                .count();

        return new FinishProductionResponse(
                garmentUnitId,
                updated == null ? EN_CALIDAD : updated.estadoProduccion(),
                completados,
                steps.size(),
                "Producción finalizada. La prenda pasó a control de calidad"
        );
    }
}
