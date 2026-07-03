package com.origincrow.productionservice.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProductionBatchItemRequest {

    private String talla;

    private String color;

    private Integer cantidad;
}