package com.origincrow.qrservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Código del QR de la prenda que el cliente quiere vincular a su perfil. */
public record ClaimGarmentRequest(
        @NotBlank(message = "El código del QR es obligatorio")
        @Size(max = 100, message = "El código del QR no es válido")
        String token
) {
}
