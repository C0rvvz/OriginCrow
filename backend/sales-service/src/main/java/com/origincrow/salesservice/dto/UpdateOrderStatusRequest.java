package com.origincrow.salesservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Cambio de estado del envío, hecho por el personal: ENVIADO o ENTREGADO. */
public record UpdateOrderStatusRequest(
        @NotBlank(message = "El estado es obligatorio")
        String estado,

        @Size(max = 60, message = "El número de guía puede tener máximo 60 caracteres")
        String numeroGuia
) {
}
