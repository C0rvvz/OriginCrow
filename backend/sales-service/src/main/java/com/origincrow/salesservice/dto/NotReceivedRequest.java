package com.origincrow.salesservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** El cliente avisa que el pedido figura entregado pero no lo recibió. */
public record NotReceivedRequest(
        @NotBlank(message = "Cuéntanos qué pasó")
        @Size(min = 10, max = 500, message = "Escribe entre 10 y 500 caracteres")
        String motivo
) {
}
