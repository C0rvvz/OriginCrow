package com.origincrow.catalogservice.dto;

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
public class ProductResponse {

    private Long id;

    private String nombre;

    private String descripcion;

    private String categoria;

    private BigDecimal precio;

    private String estado;

    private LocalDateTime fechaCreacion;

    private Long collectionId;

    private String collectionNombre;

    private Long designId;

    private String designNombre;

    private Integer limiteUnidades;

    // ---------- Datos de la tienda online ----------
    private String slug;
    private BigDecimal precioAnterior;
    private String sello;
    private String selloTipo;
    private String media;
    private Boolean destacado;
    private Integer orden;

    public ProductResponse(Long id, String nombre, String descripcion, String categoria, BigDecimal precio,
                           String estado, LocalDateTime fechaCreacion, Long collectionId, String collectionNombre,
                           Long designId, String designNombre, Integer limiteUnidades) {
        this.id = id;
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.categoria = categoria;
        this.precio = precio;
        this.estado = estado;
        this.fechaCreacion = fechaCreacion;
        this.collectionId = collectionId;
        this.collectionNombre = collectionNombre;
        this.designId = designId;
        this.designNombre = designNombre;
        this.limiteUnidades = limiteUnidades;
    }
}