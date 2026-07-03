package com.origincrow.productionservice.client;

public record ProductClientResponse(
        Long id,
        String nombre,
        Integer limiteUnidades,
        Long collectionId,
        Long designId
) {
}