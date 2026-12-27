package com.origincrow.productionservice.client;

/** Estado actual de una prenda según garment-service. */
public record GarmentStatusResponse(
        Long id,
        String estadoProduccion,
        String estadoComercial,
        String ubicacionActual
) {
}
