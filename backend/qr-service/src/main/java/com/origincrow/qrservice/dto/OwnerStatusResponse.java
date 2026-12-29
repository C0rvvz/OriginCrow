package com.origincrow.qrservice.dto;

/**
 * Respuesta pública: si la prenda ya está registrada a nombre de un cliente.
 * Nunca dice quién es el dueño.
 */
public record OwnerStatusResponse(boolean registrada) {
}
