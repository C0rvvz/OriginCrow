package com.origincrow.garmentservice.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class GarmentUnitUpdateRequest {

    private String estadoProduccion;

    private String estadoComercial;

    private String ubicacionActual;
}