package com.origincrow.productionservice.client;

public record CollectionClientResponse(
        Long id,
        String nombre,
        Integer limiteUnidades
) {
}