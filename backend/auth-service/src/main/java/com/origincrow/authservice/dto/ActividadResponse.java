package com.origincrow.authservice.dto;

import java.time.LocalDateTime;

/** Un evento de seguridad de la propia cuenta, para "Actividad reciente". */
public record ActividadResponse(LocalDateTime fecha, String tipo, String ip, String navegador) {
}
