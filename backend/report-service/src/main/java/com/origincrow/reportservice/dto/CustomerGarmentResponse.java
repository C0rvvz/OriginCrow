package com.origincrow.reportservice.dto;

public record CustomerGarmentResponse(
        Long garmentUnitId,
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
        String qrToken,
        String qrUrlPublica,
        String qrEstado,
        Integer cantidadEscaneos
) {
}