package com.origincrow.reportservice.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ReportSummaryResponse {

    private Long totalVentas;

    private BigDecimal valorTotalVentas;

    private Long prendasVendidas;

    private Long prendasDisponibles;

    private Long prendasEnProduccion;

    private Long qrEscaneados;

    private String mensaje;
}
