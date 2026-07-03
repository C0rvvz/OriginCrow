package com.origincrow.garmentservice.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class GarmentUnitResponse {

    private Long id;

    private Long productId;

    private Long collectionId;

    private Long productionBatchId;

    private Long designId;

    private Integer numeroEdicion;

    private String talla;

    private String color;

    private String estadoProduccion;

    private String estadoComercial;

    private String ubicacionActual;

    private LocalDateTime fechaCreacion;

    private LocalDateTime fechaActualizacion;
}