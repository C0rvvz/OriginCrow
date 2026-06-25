package com.origincrow.productionservice.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ProductionStepUpdateRequest {

    private String estado;

    private String observacion;

    private Long responsableId;
}