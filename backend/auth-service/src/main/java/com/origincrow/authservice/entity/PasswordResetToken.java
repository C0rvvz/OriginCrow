package com.origincrow.authservice.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/** Enlace de un solo uso para crear una contraseña nueva. Solo se guarda el hash del token. */
@Entity
@Table(name = "password_reset_tokens")
@Getter
@Setter
public class PasswordResetToken {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private AppUser user;

    @Column(name = "token_hash", nullable = false, unique = true, length = 64)
    private String tokenHash;

    @Column(name = "creado", nullable = false)
    private LocalDateTime creado;

    @Column(name = "expira", nullable = false)
    private LocalDateTime expira;

    @Column(name = "usado")
    private LocalDateTime usado;
}
