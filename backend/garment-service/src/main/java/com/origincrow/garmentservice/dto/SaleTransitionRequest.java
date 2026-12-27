package com.origincrow.garmentservice.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Petición interna (sales-service -> garment-service) para marcar o liberar una venta.
 * No es accesible desde el API Gateway.
 */
public record SaleTransitionRequest(
        @NotBlank(message = "El canal de venta es obligatorio")
        String canalVenta
) {
}
