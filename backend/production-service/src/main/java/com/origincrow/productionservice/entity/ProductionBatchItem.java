package com.origincrow.productionservice.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "production_batch_items")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProductionBatchItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String talla;

    private String color;

    private Integer cantidad;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "production_batch_id")
    private ProductionBatch productionBatch;
}