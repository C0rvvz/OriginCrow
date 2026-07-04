package com.origincrow.qrservice.client;

import java.time.LocalDateTime;

public record GarmentUnitClientResponse(
        Long id,
        Long productId,
        Long collectionId,
        Long productionBatchId,
        Long designId,
        Integer numeroEdicion,
        String talla,
        String color,
        String estadoProduccion,
        String estadoComercial,
        String ubicacionActual,
        LocalDateTime fechaCreacion,
        LocalDateTime fechaActualizacion
) {
}