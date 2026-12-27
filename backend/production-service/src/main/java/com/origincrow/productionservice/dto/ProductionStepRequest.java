package com.origincrow.productionservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ProductionStepRequest {

    @NotNull(message = "La prenda es obligatoria")
    private Long garmentUnitId;

    @NotBlank(message = "El nombre del paso es obligatorio")
    private String nombrePaso;

    private String observacion;

    private Long responsableId;

    /** Opcional. Si no se envía, el paso es obligatorio. */
    private Boolean obligatorio;
}