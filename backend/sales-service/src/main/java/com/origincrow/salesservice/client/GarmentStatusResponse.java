package com.origincrow.salesservice.client;

/** Estado actual de una prenda según garment-service (solo los campos que usa ventas). */
public record GarmentStatusResponse(
        Long id,
        Long productId,
        Integer numeroEdicion,
        String talla,
        String color,
        String estadoProduccion,
        String estadoComercial,
        String ubicacionActual
) {
}
