package com.origincrow.productionservice.client;

public record GarmentUnitClientResponse(
        Long id,
        Long productId,
        Long collectionId,
        Long designId,
        String talla,
        String color,
        Integer numeroEdicion
) {
}