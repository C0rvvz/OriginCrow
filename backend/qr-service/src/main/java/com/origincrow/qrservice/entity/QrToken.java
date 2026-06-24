package com.origincrow.qrservice.entity;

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
@Table(name = "qr_tokens")
public class QrToken {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "garment_unit_id", nullable = false)
    private Long garmentUnitId;

    @Column(nullable = false, unique = true)
    private String token;

    @Column(name = "url_publica", nullable = false)
    private String urlPublica;

    private String estado;

    @Column(name = "fecha_creacion")
    private LocalDateTime fechaCreacion;

    @Column(name = "fecha_ultimo_escaneo")
    private LocalDateTime fechaUltimoEscaneo;

    @Column(name = "cantidad_escaneos")
    private Integer cantidadEscaneos;
}