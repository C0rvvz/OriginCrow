package com.origincrow.productionservice.client;

public record GarmentUnitClientRequest(
        Long productId,
        Long collectionId,
        Long designId,
        String talla,
        String color,
        Integer numeroEdicion,
        String ubicacionActual,
        Long productionBatchId
) {
}