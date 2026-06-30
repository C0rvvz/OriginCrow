package com.origincrow.reportservice.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class SaleReportItem {

    private Long id;

    private Long garmentUnitId;

    private Long customerId;

    private String canalVenta;

    private String metodoPago;

    private String estadoPago;

    private BigDecimal total;

    private LocalDateTime fechaVenta;

    private String observacion;
}