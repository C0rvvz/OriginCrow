package com.origincrow.apigateway.security;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

import static org.assertj.core.api.Assertions.assertThat;

class AccessPolicyTest {

    private final AccessPolicy policy = new AccessPolicy();

    private static final AuthenticatedUser ADMIN = new AuthenticatedUser(1L, "admin@origincrow.co", Roles.ADMINISTRADOR);
    private static final AuthenticatedUser PRODUCCION = new AuthenticatedUser(2L, "prod@origincrow.co", Roles.PRODUCCION);
    private static final AuthenticatedUser TIENDA = new AuthenticatedUser(3L, "tienda@origincrow.co", Roles.TIENDA_FISICA);
    private static final AuthenticatedUser CLIENTE = new AuthenticatedUser(7L, "cliente@correo.com", Roles.CLIENTE);

    private AccessPolicy.Decision decide(HttpMethod method, String path, AuthenticatedUser user) {
        AccessRule rule = policy.findRule(method, path).orElseThrow();
        return policy.authorize(rule, user, path);
    }

    @Test
    @DisplayName("El catálogo y la ficha pública del QR se pueden leer sin iniciar sesión")
    void publicRoutesAllowAnonymous() {
        assertThat(decide(HttpMethod.GET, "/api/products", null)).isEqualTo(AccessPolicy.Decision.ALLOW);
        assertThat(decide(HttpMethod.GET, "/api/collections/5", null)).isEqualTo(AccessPolicy.Decision.ALLOW);
        assertThat(decide(HttpMethod.GET, "/api/public/qr/abc123", null)).isEqualTo(AccessPolicy.Decision.ALLOW);
        assertThat(decide(HttpMethod.POST, "/api/auth/login", null)).isEqualTo(AccessPolicy.Decision.ALLOW);
        assertThat(decide(HttpMethod.POST, "/api/auth/register", null)).isEqualTo(AccessPolicy.Decision.ALLOW);
    }

    @Test
    @DisplayName("Crear catálogo exige sesión y rol administrador")
    void catalogWritesRequireAdmin() {
        assertThat(decide(HttpMethod.POST, "/api/collections", null)).isEqualTo(AccessPolicy.Decision.UNAUTHENTICATED);
        assertThat(decide(HttpMethod.POST, "/api/collections", CLIENTE)).isEqualTo(AccessPolicy.Decision.FORBIDDEN);
        assertThat(decide(HttpMethod.POST, "/api/collections", PRODUCCION)).isEqualTo(AccessPolicy.Decision.FORBIDDEN);
        assertThat(decide(HttpMethod.POST, "/api/collections", ADMIN)).isEqualTo(AccessPolicy.Decision.ALLOW);
    }

    @Test
    @DisplayName("Un cliente no puede entrar a módulos internos (HU19)")
    void customerCannotAccessInternalModules() {
        assertThat(decide(HttpMethod.GET, "/api/garment-units", CLIENTE)).isEqualTo(AccessPolicy.Decision.FORBIDDEN);
        assertThat(decide(HttpMethod.GET, "/api/production-steps", CLIENTE)).isEqualTo(AccessPolicy.Decision.FORBIDDEN);
        assertThat(decide(HttpMethod.GET, "/api/inventory-movements", CLIENTE)).isEqualTo(AccessPolicy.Decision.FORBIDDEN);
        assertThat(decide(HttpMethod.GET, "/api/reports/summary", CLIENTE)).isEqualTo(AccessPolicy.Decision.FORBIDDEN);
        assertThat(decide(HttpMethod.POST, "/api/sales", CLIENTE)).isEqualTo(AccessPolicy.Decision.FORBIDDEN);
        assertThat(decide(HttpMethod.GET, "/api/auth/users", CLIENTE)).isEqualTo(AccessPolicy.Decision.FORBIDDEN);
    }

    @Test
    @DisplayName("Producción crea prendas y QR, pero no registra ventas")
    void productionPermissions() {
        assertThat(decide(HttpMethod.POST, "/api/garment-units", PRODUCCION)).isEqualTo(AccessPolicy.Decision.ALLOW);
        assertThat(decide(HttpMethod.POST, "/api/qr-tokens", PRODUCCION)).isEqualTo(AccessPolicy.Decision.ALLOW);
        assertThat(decide(HttpMethod.PATCH, "/api/production-steps/4/complete", PRODUCCION)).isEqualTo(AccessPolicy.Decision.ALLOW);
        assertThat(decide(HttpMethod.POST, "/api/sales", PRODUCCION)).isEqualTo(AccessPolicy.Decision.FORBIDDEN);
    }

    @Test
    @DisplayName("Tienda física registra ventas y movimientos, pero no crea prendas")
    void storePermissions() {
        assertThat(decide(HttpMethod.POST, "/api/sales", TIENDA)).isEqualTo(AccessPolicy.Decision.ALLOW);
        assertThat(decide(HttpMethod.POST, "/api/inventory-movements", TIENDA)).isEqualTo(AccessPolicy.Decision.ALLOW);
        assertThat(decide(HttpMethod.PATCH, "/api/garment-units/9/status", TIENDA)).isEqualTo(AccessPolicy.Decision.FORBIDDEN);
        assertThat(decide(HttpMethod.POST, "/api/garment-units", TIENDA)).isEqualTo(AccessPolicy.Decision.FORBIDDEN);
    }

    @Test
    @DisplayName("Un cliente solo ve sus propias compras y su propio perfil")
    void customerOnlySeesOwnData() {
        assertThat(decide(HttpMethod.GET, "/api/sales/customer/7", CLIENTE)).isEqualTo(AccessPolicy.Decision.ALLOW);
        assertThat(decide(HttpMethod.GET, "/api/sales/customer/8", CLIENTE)).isEqualTo(AccessPolicy.Decision.FORBIDDEN);
        assertThat(decide(HttpMethod.GET, "/api/reports/customer-profile/7", CLIENTE)).isEqualTo(AccessPolicy.Decision.ALLOW);
        assertThat(decide(HttpMethod.GET, "/api/reports/customer-profile/8", CLIENTE)).isEqualTo(AccessPolicy.Decision.FORBIDDEN);
        assertThat(decide(HttpMethod.GET, "/api/sales/customer/8", ADMIN)).isEqualTo(AccessPolicy.Decision.ALLOW);
    }

    @Test
    @DisplayName("Logout y me solo requieren sesión, sin importar el rol")
    void authenticatedOnlyRoutes() {
        assertThat(decide(HttpMethod.POST, "/api/auth/logout", null)).isEqualTo(AccessPolicy.Decision.UNAUTHENTICATED);
        assertThat(decide(HttpMethod.POST, "/api/auth/logout", CLIENTE)).isEqualTo(AccessPolicy.Decision.ALLOW);
        assertThat(decide(HttpMethod.GET, "/api/auth/me", TIENDA)).isEqualTo(AccessPolicy.Decision.ALLOW);
    }

    @Test
    @DisplayName("Las rutas sin regla se rechazan por defecto")
    void unknownRoutesHaveNoRule() {
        assertThat(policy.findRule(HttpMethod.GET, "/api/desconocida")).isEmpty();
        assertThat(policy.findRule(HttpMethod.DELETE, "/api/sales/3")).isEmpty();
        assertThat(policy.findRule(HttpMethod.POST, "/api/public/qr/abc")).isEmpty();
    }

    @Test
    @DisplayName("Las rutas internas de venta de prendas no se exponen por el gateway")
    void internalGarmentSaleRoutesAreBlocked() {
        assertThat(policy.findRule(HttpMethod.POST, "/api/garment-units/5/sell")).isEmpty();
        assertThat(policy.findRule(HttpMethod.POST, "/api/garment-units/5/release-sale")).isEmpty();
        assertThat(decide(HttpMethod.PATCH, "/api/garment-units/5/status", ADMIN)).isEqualTo(AccessPolicy.Decision.ALLOW);
    }

    @Test
    @DisplayName("Solo calidad o administrador registran revisiones de calidad")
    void qualityReviewPermissions() {
        AuthenticatedUser calidad = new AuthenticatedUser(4L, "calidad@origincrow.co", Roles.CALIDAD);

        assertThat(decide(HttpMethod.POST, "/api/quality-reviews", calidad)).isEqualTo(AccessPolicy.Decision.ALLOW);
        assertThat(decide(HttpMethod.POST, "/api/quality-reviews", PRODUCCION)).isEqualTo(AccessPolicy.Decision.FORBIDDEN);
        assertThat(decide(HttpMethod.GET, "/api/quality-reviews/garment-unit/3", TIENDA)).isEqualTo(AccessPolicy.Decision.ALLOW);
        assertThat(decide(HttpMethod.GET, "/api/quality-reviews", CLIENTE)).isEqualTo(AccessPolicy.Decision.FORBIDDEN);
    }

    @Test
    @DisplayName("Pedidos online: el cliente compra y paga; el personal gestiona el envío")
    void orderPermissions() {
        assertThat(decide(HttpMethod.POST, "/api/orders", CLIENTE)).isEqualTo(AccessPolicy.Decision.ALLOW);
        assertThat(decide(HttpMethod.POST, "/api/orders", null)).isEqualTo(AccessPolicy.Decision.UNAUTHENTICATED);
        assertThat(decide(HttpMethod.POST, "/api/orders", ADMIN)).isEqualTo(AccessPolicy.Decision.FORBIDDEN);
        assertThat(decide(HttpMethod.GET, "/api/orders/my", CLIENTE)).isEqualTo(AccessPolicy.Decision.ALLOW);
        assertThat(decide(HttpMethod.POST, "/api/orders/4/pay", CLIENTE)).isEqualTo(AccessPolicy.Decision.ALLOW);
        assertThat(decide(HttpMethod.POST, "/api/orders/4/pay", TIENDA)).isEqualTo(AccessPolicy.Decision.FORBIDDEN);
        assertThat(decide(HttpMethod.POST, "/api/orders/4/cancel", CLIENTE)).isEqualTo(AccessPolicy.Decision.ALLOW);
        assertThat(decide(HttpMethod.POST, "/api/orders/4/cancel", TIENDA)).isEqualTo(AccessPolicy.Decision.ALLOW);
        assertThat(decide(HttpMethod.GET, "/api/orders/4", CLIENTE)).isEqualTo(AccessPolicy.Decision.ALLOW);
        assertThat(decide(HttpMethod.GET, "/api/orders/4", PRODUCCION)).isEqualTo(AccessPolicy.Decision.FORBIDDEN);

        assertThat(decide(HttpMethod.GET, "/api/orders", CLIENTE)).isEqualTo(AccessPolicy.Decision.FORBIDDEN);
        assertThat(decide(HttpMethod.GET, "/api/orders", TIENDA)).isEqualTo(AccessPolicy.Decision.ALLOW);
        assertThat(decide(HttpMethod.PATCH, "/api/orders/4/status", ADMIN)).isEqualTo(AccessPolicy.Decision.ALLOW);
        assertThat(decide(HttpMethod.PATCH, "/api/orders/4/status", CLIENTE)).isEqualTo(AccessPolicy.Decision.FORBIDDEN);
        assertThat(policy.findRule(HttpMethod.DELETE, "/api/orders/4")).isEmpty();
    }

    @Test
    @DisplayName("Las rutas internas de reserva no se exponen y el historial de escaneos es solo para el personal")
    void reservationRoutesAreInternalAndScansAreStaffOnly() {
        assertThat(policy.findRule(HttpMethod.POST, "/api/garment-units/5/reserve")).isEmpty();
        assertThat(policy.findRule(HttpMethod.POST, "/api/garment-units/5/confirm-reservation")).isEmpty();
        assertThat(policy.findRule(HttpMethod.POST, "/api/garment-units/5/release-reservation")).isEmpty();

        assertThat(decide(HttpMethod.GET, "/api/qr-scans", PRODUCCION)).isEqualTo(AccessPolicy.Decision.ALLOW);
        assertThat(decide(HttpMethod.GET, "/api/qr-scans", CLIENTE)).isEqualTo(AccessPolicy.Decision.FORBIDDEN);
        assertThat(decide(HttpMethod.GET, "/api/qr-tokens/3/scans", TIENDA)).isEqualTo(AccessPolicy.Decision.ALLOW);
    }
}
