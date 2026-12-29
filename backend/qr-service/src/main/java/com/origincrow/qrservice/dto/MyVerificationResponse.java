package com.origincrow.qrservice.dto;

/** Verificación de un QR hecha por un cliente con sesión: la ficha y su relación con la prenda. */
public record MyVerificationResponse(
        QrAuthenticityResponse prenda,
        boolean registrada,
        boolean esMia,
        boolean sePuedeVincular
) {
}
