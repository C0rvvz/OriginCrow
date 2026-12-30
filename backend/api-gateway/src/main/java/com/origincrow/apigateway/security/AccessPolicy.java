package com.origincrow.apigateway.security;

import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static com.origincrow.apigateway.security.Roles.ADMINISTRADOR;
import static com.origincrow.apigateway.security.Roles.CALIDAD;
import static com.origincrow.apigateway.security.Roles.CLIENTE;
import static com.origincrow.apigateway.security.Roles.PRODUCCION;
import static com.origincrow.apigateway.security.Roles.STAFF;
import static com.origincrow.apigateway.security.Roles.TIENDA_FISICA;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.PATCH;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpMethod.PUT;

/**
 * Tabla central de permisos del API Gateway (HU19).
 * Las reglas se evalúan en orden: gana la primera que coincide.
 * Si ninguna coincide, la petición se rechaza (denegar por defecto).
 */
@Component
public class AccessPolicy {

    public enum Decision {
        ALLOW,
        UNAUTHENTICATED,
        FORBIDDEN
    }

    private static final Set<String> ADMIN = Set.of(ADMINISTRADOR);
    private static final Set<String> ADMIN_PRODUCCION = Set.of(ADMINISTRADOR, PRODUCCION);
    private static final Set<String> ADMIN_TIENDA = Set.of(ADMINISTRADOR, TIENDA_FISICA);
    private static final Set<String> ADMIN_CALIDAD = Set.of(ADMINISTRADOR, CALIDAD);
    private static final Set<String> PRODUCCION_LECTURA = Set.of(ADMINISTRADOR, PRODUCCION, CALIDAD);
    private static final Set<String> MOVIMIENTOS = Set.of(ADMINISTRADOR, PRODUCCION, TIENDA_FISICA);
    private static final Set<String> CLIENTES = Set.of(CLIENTE);
    /** Quienes pueden ver o cancelar un pedido; sales-service además exige que el cliente sea el dueño. */
    private static final Set<String> PEDIDOS = Set.of(CLIENTE, ADMINISTRADOR, TIENDA_FISICA);

    private final List<AccessRule> rules = List.of(
            // ---------- Autenticación ----------
            AccessRule.publicAccess("/api/auth/register", POST),
            AccessRule.publicAccess("/api/auth/login", POST),
            AccessRule.publicAccess("/api/auth/social/config", GET),
            AccessRule.publicAccess("/api/auth/social/google", POST),
            AccessRule.publicAccess("/api/auth/social/facebook", POST),
            AccessRule.publicAccess("/api/auth/password/forgot", POST),
            AccessRule.publicAccess("/api/auth/password/reset", POST),
            AccessRule.publicAccess("/api/auth/email/verify", POST),
            AccessRule.publicAccess("/api/auth/email/resend", POST),
            AccessRule.publicAccess("/api/auth/email/change", POST),
            AccessRule.authenticated("/api/auth/password/change", POST),
            AccessRule.authenticated("/api/auth/logout", POST),
            AccessRule.authenticated("/api/auth/me", GET),
            AccessRule.authenticated("/api/auth/perfil/**"),
            AccessRule.authenticated("/api/auth/validate", GET),
            AccessRule.roles("/api/auth/users/**", ADMIN),
            AccessRule.roles("/api/auth/security/**", ADMIN, GET),
            AccessRule.roles("/api/auth/admin-test", ADMIN, GET),

            // ---------- Catálogo: lectura pública, escritura solo administrador ----------
            AccessRule.publicAccess("/api/collections/**", GET),
            // Los diseños incluyen borradores del estudio: solo los ve el personal (Parte 5)
            AccessRule.roles("/api/designs/**", STAFF, GET),
            AccessRule.publicAccess("/api/products/**", GET),
            AccessRule.roles("/api/collections/**", ADMIN, POST, PUT, PATCH, DELETE),
            AccessRule.roles("/api/designs/**", ADMIN_PRODUCCION, POST, PUT, PATCH, DELETE),

            // ---------- Imágenes del estudio (Parte 5) ----------
            AccessRule.publicAccess("/api/files/{nombre}", GET),
            AccessRule.roles("/api/files", ADMIN_PRODUCCION, POST),
            AccessRule.roles("/api/products/**", ADMIN, POST, PUT, PATCH, DELETE),

            // ---------- Ficha pública del QR (HU7, HU20) ----------
            AccessRule.publicAccess("/api/public/qr/**", GET),

            // ---------- Tienda online: stock público y mis prendas (Parte 4) ----------
            // El stock solo muestra cuántas quedan por talla; no expone lotes ni ubicaciones.
            AccessRule.publicAccess("/api/public/stock/**", GET),
            AccessRule.roles("/api/my-garments", CLIENTES, GET, POST),
            AccessRule.roles("/api/my-garments/scans", CLIENTES, GET),
            AccessRule.roles("/api/my-garments/verify/{token}", CLIENTES, GET),

            // ---------- Prendas individuales ----------
            // El cambio manual de estado es solo para correcciones del administrador;
            // el flujo normal cambia estados desde producción, calidad, inventario y ventas.
            // /{id}/sell y /{id}/release-sale son internas: no tienen regla y quedan bloqueadas.
            AccessRule.roles("/api/garment-units/{id}/status", ADMIN, PATCH),
            AccessRule.roles("/api/garment-units", ADMIN_PRODUCCION, POST),
            AccessRule.roles("/api/garment-units/**", STAFF, GET),

            // ---------- QR interno ----------
            AccessRule.roles("/api/qr-tokens/**", ADMIN_PRODUCCION, POST),
            AccessRule.roles("/api/qr-tokens/**", STAFF, GET),

            // ---------- Producción ----------
            AccessRule.roles("/api/production-batches/**", PRODUCCION_LECTURA, GET),
            AccessRule.roles("/api/production-batches/**", ADMIN_PRODUCCION, POST, PUT, PATCH, DELETE),
            AccessRule.roles("/api/production-steps/**", PRODUCCION_LECTURA, GET),
            AccessRule.roles("/api/production-steps/**", ADMIN_PRODUCCION, POST, PUT, PATCH, DELETE),

            // ---------- Control de calidad (HU15) ----------
            AccessRule.roles("/api/quality-reviews/**", STAFF, GET),
            AccessRule.roles("/api/quality-reviews", ADMIN_CALIDAD, POST),

            // ---------- Inventario ----------
            AccessRule.roles("/api/inventory-movements/**", STAFF, GET),
            AccessRule.roles("/api/inventory-movements/**", MOVIMIENTOS, POST),

            // ---------- Ventas ----------
            AccessRule.rolesOrOwner("/api/sales/customer/{customerId}", "customerId", ADMIN_TIENDA, GET),
            AccessRule.roles("/api/sales/**", ADMIN_TIENDA, GET, POST),

            // ---------- Tienda online: pedidos (Parte 3) ----------
            // El orden importa: /my va antes que /{id}.
            AccessRule.roles("/api/orders", CLIENTES, POST),
            AccessRule.roles("/api/orders/my", CLIENTES, GET),
            AccessRule.roles("/api/orders/{id}/pay", CLIENTES, POST),
            AccessRule.roles("/api/orders/{id}/cancel", PEDIDOS, POST),
            AccessRule.roles("/api/orders/{id}/status", ADMIN_TIENDA, PATCH),
            // seguimiento del envío (lo marca el equipo) y aviso de "no me llegó" (lo hace el cliente; lo cierra el equipo)
            AccessRule.roles("/api/orders/{id}/tracking", ADMIN_TIENDA, POST),
            AccessRule.roles("/api/orders/{id}/shipping", ADMIN_TIENDA, POST),
            AccessRule.roles("/api/orders/{id}/not-received/resolve", ADMIN_TIENDA, POST),
            AccessRule.roles("/api/orders/{id}/not-received", CLIENTES, POST),
            AccessRule.roles("/api/orders/{id}", PEDIDOS, GET),
            AccessRule.roles("/api/orders", ADMIN_TIENDA, GET),

            // ---------- Historial de escaneos de QR (detección de copias) ----------
            AccessRule.roles("/api/qr-scans", STAFF, GET),

            // ---------- Reportes ----------
            AccessRule.rolesOrOwner("/api/reports/customer-profile/{customerId}", "customerId", ADMIN, GET),
            AccessRule.roles("/api/reports/**", ADMIN, GET)
    );

    public Optional<AccessRule> findRule(HttpMethod method, String path) {
        return rules.stream()
                .filter(rule -> rule.matches(method, path))
                .findFirst();
    }

    public Decision authorize(AccessRule rule, AuthenticatedUser user, String path) {
        if (rule.level() == AccessRule.AccessLevel.PUBLIC) {
            return Decision.ALLOW;
        }

        if (user == null) {
            return Decision.UNAUTHENTICATED;
        }

        if (rule.level() == AccessRule.AccessLevel.AUTHENTICATED) {
            return Decision.ALLOW;
        }

        if (rule.roles().contains(user.rol())) {
            return Decision.ALLOW;
        }

        String ownerValue = rule.extractOwnerValue(path);

        if (ownerValue != null && user.userId() != null && ownerValue.equals(String.valueOf(user.userId()))) {
            return Decision.ALLOW;
        }

        return Decision.FORBIDDEN;
    }
}
