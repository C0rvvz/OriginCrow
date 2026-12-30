package com.origincrow.salesservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Respuesta del equipo a un reclamo de "no me llegó". El cliente la ve en su pedido. */
public record ResolveClaimRequest(
        @NotBlank(message = "Escribe la respuesta para el cliente")
        @Size(max = 500, message = "La respuesta puede tener máximo 500 caracteres")
        String respuesta
) {
}
