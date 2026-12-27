package com.origincrow.productionservice.entity;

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
@Table(name = "production_steps")
public class ProductionStep {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "garment_unit_id", nullable = false)
    private Long garmentUnitId;

    @Column(name = "nombre_paso", nullable = false)
    private String nombrePaso;

    @Column(nullable = false)
    private String estado;

    private String observacion;

    @Column(name = "responsable_id")
    private Long responsableId;

    @Column(name = "fecha_creacion")
    private LocalDateTime fechaCreacion;

    @Column(name = "fecha_completado")
    private LocalDateTime fechaCompletado;

    /** Si es obligatorio, la prenda no puede pasar a control de calidad sin completarlo (HU14). */
    @Column(name = "obligatorio")
    private Boolean obligatorio = Boolean.TRUE;

    public boolean isRequired() {
        return obligatorio == null || obligatorio;
    }
}