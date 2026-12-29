package com.origincrow.qrservice.dto;

import java.time.LocalDateTime;

/** Un escaneo que hizo el cliente con su sesión iniciada. */
public record MyScanResponse(
        Long id,
        String token,
        String resultado,
        LocalDateTime fecha,
        Long garmentUnitId,
        String productoNombre,
        String productoSlug,
        boolean esMia
) {
}
