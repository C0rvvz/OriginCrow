package com.origincrow.authservice.dto;

import java.time.LocalDateTime;

public record UserSummaryResponse(
        Long id,
        String nombre,
        String correo,
        String rol,
        String estado,
        LocalDateTime fechaRegistro
) {
}
