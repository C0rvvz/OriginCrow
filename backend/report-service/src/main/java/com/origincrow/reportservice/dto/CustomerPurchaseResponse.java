package com.origincrow.reportservice.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record CustomerPurchaseResponse(
        Long saleId,
        Long garmentUnitId,
        String canalVenta,
        String metodoPago,
        String estadoPago,
        BigDecimal total,
        LocalDateTime fechaVenta,
        String observacion
) {
}