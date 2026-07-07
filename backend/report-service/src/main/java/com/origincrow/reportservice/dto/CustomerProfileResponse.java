package com.origincrow.reportservice.dto;

import java.math.BigDecimal;
import java.util.List;

public record CustomerProfileResponse(
        Long customerId,
        Long cantidadCompras,
        Long comprasAprobadas,
        BigDecimal valorTotalComprado,
        List<CustomerPurchaseResponse> compras,
        List<CustomerGarmentResponse> prendasVinculadas
) {
}