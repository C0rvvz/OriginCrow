package com.origincrow.catalogservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/** Cambio de estado de un diseño: BORRADOR → EN_REVISION → APROBADO (o ARCHIVADO). */
public record DesignStateRequest(
        @NotBlank(message = "El estado es obligatorio")
        @Pattern(regexp = "^(BORRADOR|EN_REVISION|APROBADO|ARCHIVADO)$", message = "Estado de diseño no válido")
        String estado
) {
}
