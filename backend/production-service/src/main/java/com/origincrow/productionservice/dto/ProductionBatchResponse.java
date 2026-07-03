package com.origincrow.productionservice.dto;

import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProductionBatchResponse {

    private Long id;

    private Long productId;

    private Long collectionId;

    private Long designId;

    private Integer cantidadTotal;

    private String estado;

    private String responsable;

    private String observaciones;

    private LocalDateTime fechaCreacion;

    private LocalDateTime fechaActualizacion;

    private List<ProductionBatchItemResponse> items;
}