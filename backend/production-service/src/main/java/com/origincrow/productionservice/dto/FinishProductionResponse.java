package com.origincrow.productionservice.dto;

public record FinishProductionResponse(
        Long garmentUnitId,
        String estadoProduccion,
        long pasosCompletados,
        long pasosTotales,
        String mensaje
) {
}
