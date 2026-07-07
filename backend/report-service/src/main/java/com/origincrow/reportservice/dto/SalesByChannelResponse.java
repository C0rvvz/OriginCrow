package com.origincrow.reportservice.dto;

import java.math.BigDecimal;

public record SalesByChannelResponse(
        String canalVenta,
        Long cantidadVentas,
        Long ventasAprobadas,
        BigDecimal valorTotal
) {
}