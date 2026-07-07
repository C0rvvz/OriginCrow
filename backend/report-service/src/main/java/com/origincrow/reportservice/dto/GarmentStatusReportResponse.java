package com.origincrow.reportservice.dto;

public record GarmentStatusReportResponse(
        String estadoProduccion,
        Long cantidadPrendas
) {
}