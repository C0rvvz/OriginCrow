package com.origincrow.productionservice.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProductionBatchItemResponse {

    private Long id;

    private String talla;

    private String color;

    private Integer cantidad;
}