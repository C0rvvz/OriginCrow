package com.origincrow.garmentservice.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "garment_units")
public class GarmentUnit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(name = "collection_id", nullable = false)
    private Long collectionId;

    @Column(name = "production_batch_id", nullable = true)
    private Long productionBatchId;

    @Column(name = "design_id", nullable = false)
    private Long designId;

    @Column(name = "numero_edicion", nullable = false)
    private Integer numeroEdicion;

    private String talla;

    private String color;

    @Column(name = "estado_produccion")
    private String estadoProduccion;

    @Column(name = "estado_comercial")
    private String estadoComercial;

    @Column(name = "ubicacion_actual")
    private String ubicacionActual;

    @Column(name = "fecha_creacion")
    private LocalDateTime fechaCreacion;

    @Column(name = "fecha_actualizacion")
    private LocalDateTime fechaActualizacion;
}