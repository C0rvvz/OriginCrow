package com.origincrow.productionservice.dto;

import java.time.LocalDateTime;

public record QualityReviewResponse(
        Long id,
        Long garmentUnitId,
        String resultado,
        Boolean tallaCorrecta,
        Boolean colorCorrecto,
        Boolean disenoCorrecto,
        Boolean estampadoCorrecto,
        Boolean acabadoCorrecto,
        Boolean qrFunciona,
        String observacion,
        Long revisorId,
        LocalDateTime fechaRevision
) {
}
