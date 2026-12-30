package com.origincrow.salesservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Paso del envío que marca el equipo: RECOGIDO, EN_CAMINO, EN_CIUDAD o EN_REPARTO. */
public record TrackingStepRequest(
        @NotBlank(message = "El paso es obligatorio")
        String paso,

        @Size(max = 200, message = "La nota puede tener máximo 200 caracteres")
        String nota
) {
}
