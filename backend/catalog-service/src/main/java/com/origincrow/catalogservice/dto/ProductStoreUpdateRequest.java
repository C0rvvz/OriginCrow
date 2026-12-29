package com.origincrow.catalogservice.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * Cambios del administrador a cómo se muestra un producto en la tienda online.
 * Solo se actualizan los campos que vienen con valor.
 */
public record ProductStoreUpdateRequest(
        @Positive(message = "El precio debe ser mayor que cero")
        BigDecimal precio,

        @PositiveOrZero(message = "El precio anterior no puede ser negativo")
        BigDecimal precioAnterior,

        /** true quita el precio anterior (el producto deja de estar en descuento). */
        Boolean quitarDescuento,

        @Size(max = 40, message = "El sello puede tener máximo 40 caracteres")
        String sello,

        @Pattern(regexp = "^(oro|rojo)?$", message = "El tipo de sello debe ser oro o rojo")
        String selloTipo,

        @Size(max = 4000, message = "Las fotos pueden ocupar máximo 4000 caracteres")
        String media,

        Boolean destacado,

        Integer orden,

        @Pattern(regexp = "^(ACTIVO|INACTIVO)$", message = "El estado debe ser ACTIVO o INACTIVO")
        String estado
) {
}
