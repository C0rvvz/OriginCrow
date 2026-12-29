package com.origincrow.authservice.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** Dirección de envío guardada por el cliente (máximo 5). */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "direcciones", indexes = @Index(name = "idx_direcciones_usuario", columnList = "user_id"))
public class Direccion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private AppUser user;

    /** Casa, Oficina… */
    @Column(nullable = false, length = 40)
    private String alias;

    @Column(nullable = false, length = 120)
    private String destinatario;

    @Column(nullable = false, length = 30)
    private String telefono;

    @Column(nullable = false, length = 60)
    private String departamento;

    @Column(nullable = false, length = 80)
    private String ciudad;

    @Column(nullable = false, length = 160)
    private String direccion;

    /** Apartamento, torre, interior. */
    @Column(length = 80)
    private String detalle;

    @Column(length = 80)
    private String barrio;

    @Column(length = 200)
    private String indicaciones;

    @Column(nullable = false)
    private boolean predeterminada;

    @Column(nullable = false)
    private LocalDateTime creada;
}
