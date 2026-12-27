package com.origincrow.productionservice.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Checklist de control de calidad. La prenda se aprueba solo si todos los puntos son correctos.
 */
public record QualityReviewRequest(
        @NotNull(message = "La prenda es obligatoria")
        Long garmentUnitId,

        @NotNull(message = "Indique si la talla es correcta")
        Boolean tallaCorrecta,

        @NotNull(message = "Indique si el color es correcto")
        Boolean colorCorrecto,

        @NotNull(message = "Indique si el diseño es correcto")
        Boolean disenoCorrecto,

        @NotNull(message = "Indique si el estampado es correcto")
        Boolean estampadoCorrecto,

        @NotNull(message = "Indique si el acabado es correcto")
        Boolean acabadoCorrecto,

        @NotNull(message = "Indique si el QR funciona")
        Boolean qrFunciona,

        @Size(max = 1000, message = "La observación no puede superar 1000 caracteres")
        String observacion
) {

    public boolean allChecksPassed() {
        return Boolean.TRUE.equals(tallaCorrecta)
                && Boolean.TRUE.equals(colorCorrecto)
                && Boolean.TRUE.equals(disenoCorrecto)
                && Boolean.TRUE.equals(estampadoCorrecto)
                && Boolean.TRUE.equals(acabadoCorrecto)
                && Boolean.TRUE.equals(qrFunciona);
    }
}
