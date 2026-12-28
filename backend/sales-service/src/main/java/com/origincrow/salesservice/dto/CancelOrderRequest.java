package com.origincrow.salesservice.dto;

import jakarta.validation.constraints.Size;

/** Cancelación de un pedido pendiente de pago. El motivo es opcional. */
public record CancelOrderRequest(
        @Size(max = 200, message = "El motivo puede tener máximo 200 caracteres")
        String motivo
) {
}
