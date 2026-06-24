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
}