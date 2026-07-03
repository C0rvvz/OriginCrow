package com.origincrow.productionservice.dto;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProductionBatchRequest {

    private Long productId;

    private Long collectionId;

    private Long designId;

    private String responsable;

    private String observaciones;

    private List<ProductionBatchItemRequest> items;
}