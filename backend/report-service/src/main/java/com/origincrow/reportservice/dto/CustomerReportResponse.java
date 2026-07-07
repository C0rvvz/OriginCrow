package com.origincrow.reportservice.dto;

import java.math.BigDecimal;

public record CustomerReportResponse(
        Long customerId,
        Long cantidadCompras,
        Long comprasAprobadas,
        BigDecimal valorTotalComprado
) {
}