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
        // seguimiento del envío y aviso de "no me llegó"
        assertThat(decide(HttpMethod.POST, "/api/orders/4/tracking", TIENDA)).isEqualTo(AccessPolicy.Decision.ALLOW);
        assertThat(decide(HttpMethod.POST, "/api/orders/4/tracking", CLIENTE)).isEqualTo(AccessPolicy.Decision.FORBIDDEN);
        assertThat(decide(HttpMethod.POST, "/api/orders/4/shipping", TIENDA)).isEqualTo(AccessPolicy.Decision.ALLOW);
        assertThat(decide(HttpMethod.POST, "/api/orders/4/shipping", CLIENTE)).isEqualTo(AccessPolicy.Decision.FORBIDDEN);
        assertThat(decide(HttpMethod.POST, "/api/orders/4/not-received", CLIENTE)).isEqualTo(AccessPolicy.Decision.ALLOW);
        assertThat(decide(HttpMethod.POST, "/api/orders/4/not-received", TIENDA)).isEqualTo(AccessPolicy.Decision.FORBIDDEN);
        assertThat(decide(HttpMethod.POST, "/api/orders/4/not-received", null)).isEqualTo(AccessPolicy.Decision.UNAUTHENTICATED);
        assertThat(decide(HttpMethod.POST, "/api/orders/4/not-received/resolve", ADMIN)).isEqualTo(AccessPolicy.Decision.ALLOW);
        assertThat(decide(HttpMethod.POST, "/api/orders/4/not-received/resolve", CLIENTE)).isEqualTo(AccessPolicy.Decision.FORBIDDEN);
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

    @Test
    @DisplayName("Parte 4: el stock es público y mis prendas son solo del cliente con sesión")
    void storeStockIsPublicAndMyGarmentsNeedCustomer() {
        assertThat(decide(HttpMethod.GET, "/api/public/stock", null)).isEqualTo(AccessPolicy.Decision.ALLOW);
        assertThat(decide(HttpMethod.GET, "/api/public/stock/product/4", null)).isEqualTo(AccessPolicy.Decision.ALLOW);
        assertThat(decide(HttpMethod.GET, "/api/public/qr/abc/owner", null)).isEqualTo(AccessPolicy.Decision.ALLOW);
        assertThat(policy.findRule(HttpMethod.POST, "/api/public/stock")).isEmpty();

        assertThat(decide(HttpMethod.GET, "/api/my-garments", null)).isEqualTo(AccessPolicy.Decision.UNAUTHENTICATED);
        assertThat(decide(HttpMethod.POST, "/api/my-garments", CLIENTE)).isEqualTo(AccessPolicy.Decision.ALLOW);
        assertThat(decide(HttpMethod.GET, "/api/my-garments/scans", CLIENTE)).isEqualTo(AccessPolicy.Decision.ALLOW);
        assertThat(decide(HttpMethod.GET, "/api/my-garments/verify/abc", CLIENTE)).isEqualTo(AccessPolicy.Decision.ALLOW);
        assertThat(decide(HttpMethod.GET, "/api/my-garments", TIENDA)).isEqualTo(AccessPolicy.Decision.FORBIDDEN);
        assertThat(policy.findRule(HttpMethod.DELETE, "/api/my-garments/3")).isEmpty();
    }

    @Test
    @DisplayName("El administrador puede editar precios y fotos de un producto; un cliente no")
    void productPatchIsAdminOnly() {
        assertThat(decide(HttpMethod.PATCH, "/api/products/3", ADMIN)).isEqualTo(AccessPolicy.Decision.ALLOW);
        assertThat(decide(HttpMethod.PATCH, "/api/products/3", CLIENTE)).isEqualTo(AccessPolicy.Decision.FORBIDDEN);
        assertThat(decide(HttpMethod.GET, "/api/products/slug/hoodie-rojo", null)).isEqualTo(AccessPolicy.Decision.ALLOW);
    }

    @Test
    @DisplayName("Parte 5: los diseños solo los ve el personal; producción los guarda y las imágenes son públicas")
    void designsAndFilesPermissions() {
        assertThat(decide(HttpMethod.GET, "/api/designs", null)).isEqualTo(AccessPolicy.Decision.UNAUTHENTICATED);
        assertThat(decide(HttpMethod.GET, "/api/designs/3", CLIENTE)).isEqualTo(AccessPolicy.Decision.FORBIDDEN);
        assertThat(decide(HttpMethod.GET, "/api/designs/3", TIENDA)).isEqualTo(AccessPolicy.Decision.ALLOW);
        assertThat(decide(HttpMethod.PUT, "/api/designs/3", PRODUCCION)).isEqualTo(AccessPolicy.Decision.ALLOW);
        assertThat(decide(HttpMethod.PATCH, "/api/designs/3/estado", PRODUCCION)).isEqualTo(AccessPolicy.Decision.ALLOW);
        assertThat(decide(HttpMethod.DELETE, "/api/designs/3", TIENDA)).isEqualTo(AccessPolicy.Decision.FORBIDDEN);

        assertThat(decide(HttpMethod.GET, "/api/files/abc.png", null)).isEqualTo(AccessPolicy.Decision.ALLOW);
        assertThat(decide(HttpMethod.POST, "/api/files", PRODUCCION)).isEqualTo(AccessPolicy.Decision.ALLOW);
        assertThat(decide(HttpMethod.POST, "/api/files", CLIENTE)).isEqualTo(AccessPolicy.Decision.FORBIDDEN);
        assertThat(decide(HttpMethod.POST, "/api/files", null)).isEqualTo(AccessPolicy.Decision.UNAUTHENTICATED);
        assertThat(policy.findRule(HttpMethod.DELETE, "/api/files/abc.png")).isEmpty();
    }

    @Test
    @DisplayName("Recuperar contraseña y entrar con Google/Facebook son públicos; cambiarla exige sesión")
    void rutasDeContrasena() {
        assertThat(decide(HttpMethod.POST, "/api/auth/password/forgot", null)).isEqualTo(AccessPolicy.Decision.ALLOW);
        assertThat(decide(HttpMethod.POST, "/api/auth/password/reset", null)).isEqualTo(AccessPolicy.Decision.ALLOW);
        assertThat(decide(HttpMethod.GET, "/api/auth/social/config", null)).isEqualTo(AccessPolicy.Decision.ALLOW);
        assertThat(decide(HttpMethod.POST, "/api/auth/social/google", null)).isEqualTo(AccessPolicy.Decision.ALLOW);
        assertThat(decide(HttpMethod.POST, "/api/auth/password/change", null)).isEqualTo(AccessPolicy.Decision.UNAUTHENTICATED);
        assertThat(decide(HttpMethod.POST, "/api/auth/password/change", CLIENTE)).isEqualTo(AccessPolicy.Decision.ALLOW);
    }

    @Test
    @DisplayName("Confirmar, reenviar y corregir el correo se hacen sin sesión (la cuenta aún no puede entrar)")
    void rutasDeVerificacionDeCorreo() {
        assertThat(decide(HttpMethod.POST, "/api/auth/email/verify", null)).isEqualTo(AccessPolicy.Decision.ALLOW);
        assertThat(decide(HttpMethod.POST, "/api/auth/email/resend", null)).isEqualTo(AccessPolicy.Decision.ALLOW);
        assertThat(decide(HttpMethod.POST, "/api/auth/email/change", null)).isEqualTo(AccessPolicy.Decision.ALLOW);
        assertThat(policy.findRule(HttpMethod.GET, "/api/auth/email/verify")).isEmpty();
    }

    @Test
    @DisplayName("El perfil (datos, direcciones, eliminar cuenta) pide sesión, sea quien sea")
    void perfilPideSesion() {
        assertThat(decide(HttpMethod.GET, "/api/auth/perfil", null)).isEqualTo(AccessPolicy.Decision.UNAUTHENTICATED);
        assertThat(decide(HttpMethod.POST, "/api/auth/perfil/eliminar", null)).isEqualTo(AccessPolicy.Decision.UNAUTHENTICATED);
        assertThat(decide(HttpMethod.DELETE, "/api/auth/perfil/direcciones/3", null)).isEqualTo(AccessPolicy.Decision.UNAUTHENTICATED);
        assertThat(decide(HttpMethod.GET, "/api/auth/perfil", CLIENTE)).isEqualTo(AccessPolicy.Decision.ALLOW);
        assertThat(decide(HttpMethod.PUT, "/api/auth/perfil", CLIENTE)).isEqualTo(AccessPolicy.Decision.ALLOW);
        assertThat(decide(HttpMethod.POST, "/api/auth/perfil/sesiones/cerrar", CLIENTE)).isEqualTo(AccessPolicy.Decision.ALLOW);
    }

    @Test
    @DisplayName("El registro de seguridad y el cierre de sesiones son solo del administrador")
    void seguridadSoloAdmin() {
        assertThat(decide(HttpMethod.GET, "/api/auth/security/events", null)).isEqualTo(AccessPolicy.Decision.UNAUTHENTICATED);
        assertThat(decide(HttpMethod.GET, "/api/auth/security/events", CLIENTE)).isEqualTo(AccessPolicy.Decision.FORBIDDEN);
        assertThat(decide(HttpMethod.GET, "/api/auth/security/events", PRODUCCION)).isEqualTo(AccessPolicy.Decision.FORBIDDEN);
        assertThat(decide(HttpMethod.GET, "/api/auth/security/events", ADMIN)).isEqualTo(AccessPolicy.Decision.ALLOW);
        assertThat(decide(HttpMethod.POST, "/api/auth/users/9/cerrar-sesiones", TIENDA)).isEqualTo(AccessPolicy.Decision.FORBIDDEN);
        assertThat(decide(HttpMethod.POST, "/api/auth/users/9/cerrar-sesiones", ADMIN)).isEqualTo(AccessPolicy.Decision.ALLOW);
    }
}
