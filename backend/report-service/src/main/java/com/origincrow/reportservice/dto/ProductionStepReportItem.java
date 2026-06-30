package com.origincrow.reportservice.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ProductionStepReportItem {

    private Long id;

    private Long garmentUnitId;

    private String nombrePaso;

    private String estado;

    private String observacion;

    private Long responsableId;

    private LocalDateTime fechaCreacion;

    private LocalDateTime fechaCompletado;
}