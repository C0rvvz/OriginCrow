package com.origincrow.catalogservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class DesignRequest {

    @NotBlank(message = "El nombre del diseño es obligatorio")
    private String nombre;

    private String descripcion;

    private String imagenUrl;

    private String colorPrincipal;

    @NotNull(message = "La colección es obligatoria")
    private Long collectionId;
}