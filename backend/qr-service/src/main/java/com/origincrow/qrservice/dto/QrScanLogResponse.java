package com.origincrow.qrservice.dto;

import java.time.LocalDateTime;

public record QrScanLogResponse(
        Long id,
        Long qrTokenId,
        Long garmentUnitId,
        String tokenConsultado,
        String resultado,
        LocalDateTime fecha
) {
}
