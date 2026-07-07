package com.origincrow.reportservice.dto;

import java.math.BigDecimal;
import java.util.List;

public record CustomerGeneralReportResponse(
        Long totalClientesConCompras,
        Long totalComprasRegistradas,
        Long comprasAprobadas,
        BigDecimal valorTotalComprasAprobadas,
        List<CustomerReportResponse> clientes
) {
}