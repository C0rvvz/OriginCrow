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
public class CollectionResponse {

    private Long id;

    private String nombre;

    private String descripcion;

    private LocalDateTime fechaLanzamiento;

    private String estado;

    private LocalDateTime fechaCreacion;

    private Integer limiteUnidades;
}