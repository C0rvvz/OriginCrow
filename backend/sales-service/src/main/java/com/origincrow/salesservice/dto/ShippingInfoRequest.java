package com.origincrow.salesservice.dto;

import com.origincrow.salesservice.entity.OrderStates;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Corrige la transportadora y la guía de un pedido ya despachado (a veces la guía llega después). */
public record ShippingInfoRequest(
        @NotBlank(message = "Elige la transportadora")
        @Pattern(regexp = OrderStates.TRANSPORTADORAS_REGEX, message = "Transportadora no válida")
        String transportadora,

        @Size(max = 60, message = "El número de guía puede tener máximo 60 caracteres")
        @Pattern(regexp = "^$|^[A-Za-z0-9-]+$", message = "El número de guía solo lleva letras, números y guiones")
        String numeroGuia
) {
}
