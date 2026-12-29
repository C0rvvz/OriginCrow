package com.origincrow.catalogservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ProductRequest {

    @NotBlank(message = "El nombre del producto es obligatorio")
    private String nombre;

    private String descripcion;

    private String categoria;

    @NotNull(message = "El precio es obligatorio")
    private BigDecimal precio;

    @NotNull(message = "La colección es obligatoria")
    private Long collectionId;

    @NotNull(message = "El diseño es obligatorio")
    private Long designId;

    private Integer limiteUnidades;

    // ---------- Datos de la tienda online (opcionales) ----------

    @Pattern(regexp = "^[a-z0-9]+(-[a-z0-9]+)*$", message = "El slug solo puede tener minúsculas, números y guiones")
    @Size(max = 60, message = "El slug puede tener máximo 60 caracteres")
    private String slug;

    @PositiveOrZero(message = "El precio anterior no puede ser negativo")
    private BigDecimal precioAnterior;

    @Size(max = 40, message = "El sello puede tener máximo 40 caracteres")
    private String sello;

    @Pattern(regexp = "^(oro|rojo)?$", message = "El tipo de sello debe ser oro o rojo")
    private String selloTipo;

    @Size(max = 4000, message = "Las fotos pueden ocupar máximo 4000 caracteres")
    private String media;

    private Boolean destacado;

    private Integer orden;
}