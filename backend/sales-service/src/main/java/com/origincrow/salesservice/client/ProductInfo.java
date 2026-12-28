package com.origincrow.salesservice.client;

import java.math.BigDecimal;

/** Datos de un producto del catálogo que necesita un pedido: nombre, precio y si está activo. */
public record ProductInfo(
        Long id,
        String nombre,
        BigDecimal precio,
        String estado
) {
}
