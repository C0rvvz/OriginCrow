package com.origincrow.salesservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Pedido de la tienda online. El cliente solo elige prendas y datos de envío:
 * el precio lo pone el catálogo y el dueño del pedido lo pone el API Gateway.
 */
public record CreateOrderRequest(
        @NotEmpty(message = "El pedido debe tener al menos una prenda")
        @Size(max = 5, message = "Un pedido puede tener máximo 5 prendas")
        List<@NotNull(message = "Hay una prenda sin identificador") Long> garmentUnitIds,

        @NotBlank(message = "El nombre de quien recibe es obligatorio")
        @Size(max = 120, message = "El nombre puede tener máximo 120 caracteres")
        String nombreDestinatario,

        @NotBlank(message = "El teléfono es obligatorio")
        @Size(max = 30, message = "El teléfono puede tener máximo 30 caracteres")
        String telefono,

        @NotBlank(message = "La dirección de envío es obligatoria")
        @Size(max = 255, message = "La dirección puede tener máximo 255 caracteres")
        String direccionEnvio,

        @NotBlank(message = "La ciudad es obligatoria")
        @Size(max = 80, message = "La ciudad puede tener máximo 80 caracteres")
        String ciudad,

        @Size(max = 500, message = "Las notas pueden tener máximo 500 caracteres")
        String notas,

        /** Código de descuento opcional (ej. CROW10). */
        @Size(max = 30, message = "El código de descuento no es válido")
        String cupon
) {

    /** Pedido sin cupón (compatibilidad con la Parte 3). */
    public CreateOrderRequest(List<Long> garmentUnitIds, String nombreDestinatario, String telefono,
                              String direccionEnvio, String ciudad, String notas) {
        this(garmentUnitIds, nombreDestinatario, telefono, direccionEnvio, ciudad, notas, null);
    }
}
