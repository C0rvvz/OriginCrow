package com.origincrow.authservice.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/** Registro de accesos y cambios de seguridad (inicios de sesión, bloqueos, contraseñas). */
@Entity
@Table(name = "security_events", indexes = {@Index(name = "ix_sec_fecha", columnList = "fecha"), @Index(name = "ix_sec_correo", columnList = "correo")})
@Getter
@Setter
public class SecurityEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDateTime fecha;

    @Column(nullable = false, length = 30)
    private String tipo;

    @Column(length = 160)
    private String correo;

    @Column(length = 64)
    private String ip;

    @Column(name = "navegador", length = 200)
    private String navegador;

    @Column(length = 200)
    private String detalle;
}
