package com.origincrow.qrservice.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class QrTokenRequest {

    @NotNull(message = "La prenda es obligatoria")
    private Long garmentUnitId;
}