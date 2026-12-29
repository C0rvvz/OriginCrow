package com.origincrow.catalogservice.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "products")
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nombre;

    private String descripcion;

    private String categoria;

    private BigDecimal precio;

    private String estado;

    private Integer limiteUnidades;

    @Column(name = "fecha_creacion")
    private LocalDateTime fechaCreacion;

    @ManyToOne
    @JoinColumn(name = "collection_id", nullable = false)
    private Collection collection;

    @ManyToOne
    @JoinColumn(name = "design_id", nullable = false)
    private Design design;

    // ---------- Datos de la tienda online (Parte 4) ----------

    /** Identificador corto para la URL de la tienda (ej. "camiseta-duelo"). */
    @Column(unique = true, length = 60)
    private String slug;

    /** Precio antes del descuento; vacío si no hay descuento. */
    @Column(name = "precio_anterior")
    private BigDecimal precioAnterior;

    /** Etiqueta que se muestra en la tarjeta (ej. "Nuevo", "Más vendida"). */
    @Column(length = 40)
    private String sello;

    /** Estilo de la etiqueta: oro o rojo. */
    @Column(name = "sello_tipo", length = 10)
    private String selloTipo;

    /** Fotos del producto en JSON (frente, espalda, colgada, detalles...), lo interpreta el frontend. */
    @Column(columnDefinition = "TEXT")
    private String media;

    /** Si sale en "El drop" de la página de inicio. */
    private Boolean destacado;

    /** Orden de aparición en la tienda (menor primero). */
    private Integer orden;
}