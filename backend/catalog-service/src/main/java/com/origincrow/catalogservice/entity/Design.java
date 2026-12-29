package com.origincrow.catalogservice.entity;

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
@Table(name = "designs")
public class Design {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nombre;

    private String descripcion;

    @Column(name = "imagen_url")
    private String imagenUrl;

    @Column(name = "color_principal")
    private String colorPrincipal;

    private String estado;

    @Column(name = "fecha_creacion")
    private LocalDateTime fechaCreacion;

    @ManyToOne
    @JoinColumn(name = "collection_id", nullable = false)
    private Collection collection;

    // ---------- Estudio de diseño (Parte 5) ----------

    /** Prenda base del estudio: oversize, regular o crop. */
    @Column(length = 20)
    private String prenda;

    /** Todo lo que el estudio necesita para reabrir el diseño (capas, tela, escena), en JSON. */
    @Lob
    private String datos;

    @Column(name = "fecha_actualizacion")
    private LocalDateTime fechaActualizacion;
}