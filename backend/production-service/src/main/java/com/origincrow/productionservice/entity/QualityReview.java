package com.origincrow.productionservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** Revisión de control de calidad de una prenda (HU15). */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "quality_reviews")
public class QualityReview {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "garment_unit_id", nullable = false)
    private Long garmentUnitId;

    /** APROBADA o RECHAZADA. */
    @Column(nullable = false)
    private String resultado;

    @Column(name = "talla_correcta", nullable = false)
    private Boolean tallaCorrecta;

    @Column(name = "color_correcto", nullable = false)
    private Boolean colorCorrecto;

    @Column(name = "diseno_correcto", nullable = false)
    private Boolean disenoCorrecto;

    @Column(name = "estampado_correcto", nullable = false)
    private Boolean estampadoCorrecto;

    @Column(name = "acabado_correcto", nullable = false)
    private Boolean acabadoCorrecto;

    @Column(name = "qr_funciona", nullable = false)
    private Boolean qrFunciona;

    @Column(length = 1000)
    private String observacion;

    @Column(name = "revisor_id")
    private Long revisorId;

    @Column(name = "fecha_revision", nullable = false)
    private LocalDateTime fechaRevision;
}
