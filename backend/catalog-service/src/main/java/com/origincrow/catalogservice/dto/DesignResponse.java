package com.origincrow.catalogservice.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class DesignResponse {

    private Long id;

    private String nombre;

    private String descripcion;

    private String imagenUrl;

    private String colorPrincipal;

    private String estado;

    private LocalDateTime fechaCreacion;

    private Long collectionId;

    private String collectionNombre;

    // ---------- Estudio de diseño ----------
    private String prenda;
    private String datos;
    private LocalDateTime fechaActualizacion;
    /** Productos de la tienda que usan este diseño (si tiene, no se puede borrar). */
    private long productos;

    public DesignResponse(Long id, String nombre, String descripcion, String imagenUrl, String colorPrincipal,
                          String estado, LocalDateTime fechaCreacion, Long collectionId, String collectionNombre) {
        this.id = id;
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.imagenUrl = imagenUrl;
        this.colorPrincipal = colorPrincipal;
        this.estado = estado;
        this.fechaCreacion = fechaCreacion;
        this.collectionId = collectionId;
        this.collectionNombre = collectionNombre;
    }
}