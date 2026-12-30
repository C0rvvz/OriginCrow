package com.origincrow.salesservice.dto;

import com.origincrow.salesservice.entity.OrderStates;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Cambio de estado del envío, hecho por el personal: ENVIADO o ENTREGADO. */
public record UpdateOrderStatusRequest(
        @NotBlank(message = "El estado es obligatorio")
        String estado,

        @Size(max = 60, message = "El número de guía puede tener máximo 60 caracteres")
        @Pattern(regexp = "^$|^[A-Za-z0-9-]+$", message = "El número de guía solo lleva letras, números y guiones")
        String numeroGuia,

        @Pattern(regexp = OrderStates.TRANSPORTADORAS_REGEX, message = "Transportadora no válida")
        String transportadora
) {
    public UpdateOrderStatusRequest(String estado, String numeroGuia) {
        this(estado, numeroGuia, null);
    }
}
