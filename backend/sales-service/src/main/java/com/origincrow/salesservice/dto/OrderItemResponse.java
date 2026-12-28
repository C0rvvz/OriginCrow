package com.origincrow.salesservice.dto;

import java.math.BigDecimal;

public record OrderItemResponse(
        Long id,
        Long garmentUnitId,
        Long productId,
        String nombreProducto,
        String talla,
        String color,
        Integer numeroEdicion,
        BigDecimal precioUnitario,
        String estadoReserva
) {
}
