package com.origincrow.productionservice.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ProductionStepResponse {

    private Long id;

    private Long garmentUnitId;

    private String nombrePaso;

    private String estado;

    private String observacion;

    private Long responsableId;

    private LocalDateTime fechaCreacion;

    private LocalDateTime fechaCompletado;

    private Boolean obligatorio;
}