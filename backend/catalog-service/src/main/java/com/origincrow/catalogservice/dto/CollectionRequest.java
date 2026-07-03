package com.origincrow.catalogservice.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CollectionRequest {

    @NotBlank(message = "El nombre de la colección es obligatorio")
    private String nombre;

    private String descripcion;

    private LocalDateTime fechaLanzamiento;

    private Integer limiteUnidades;
}