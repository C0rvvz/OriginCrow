package com.origincrow.qrservice.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Prenda vinculada al perfil de un cliente ("mis prendas").
 * Cada prenda única solo puede tener un dueño: lo garantiza la restricción única de garment_unit_id.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "garment_claims",
        uniqueConstraints = @UniqueConstraint(name = "uk_garment_claims_garment_unit", columnNames = "garment_unit_id"),
        indexes = @Index(name = "idx_garment_claims_customer", columnList = "customer_id"))
public class GarmentClaim {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "garment_unit_id", nullable = false)
    private Long garmentUnitId;

    @Column(name = "qr_token_id", nullable = false)
    private Long qrTokenId;

    @Column(name = "customer_id", nullable = false)
    private Long customerId;

    @Column(name = "fecha_vinculacion", nullable = false)
    private LocalDateTime fechaVinculacion;
}
