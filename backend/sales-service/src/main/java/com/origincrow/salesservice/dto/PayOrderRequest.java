package com.origincrow.salesservice.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Pago en modo sandbox: no se envían datos de tarjeta. simularResultado indica qué
 * respondería la pasarela (APROBADO o RECHAZADO). Cuando se conecte una pasarela real,
 * este campo desaparece y el resultado llega por la confirmación de la pasarela.
 */
public record PayOrderRequest(
        @NotBlank(message = "El método de pago es obligatorio")
        String metodoPago,

        @NotBlank(message = "Indica el resultado a simular: APROBADO o RECHAZADO")
        String simularResultado
) {
}
