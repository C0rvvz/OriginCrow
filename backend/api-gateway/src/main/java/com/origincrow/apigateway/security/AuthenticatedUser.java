package com.origincrow.apigateway.security;

/**
 * Usuario validado por auth-service. El gateway lo reenvía a los microservicios
 * en las cabeceras X-User-Id, X-User-Email y X-User-Role.
 */
public record AuthenticatedUser(Long userId, String correo, String rol) {
}
