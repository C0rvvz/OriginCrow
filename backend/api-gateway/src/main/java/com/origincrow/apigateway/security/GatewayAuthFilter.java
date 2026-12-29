package com.origincrow.apigateway.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collections;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Filtro de seguridad del API Gateway (HU19).
 *
 * 1. Elimina cualquier cabecera X-User-* que venga del cliente (no se puede falsificar identidad).
 * 2. Busca la regla de acceso de la ruta; si no hay, rechaza (denegar por defecto).
 * 3. Si la ruta no es pública, valida el token con auth-service.
 * 4. Verifica el rol y reenvía el usuario a los microservicios en cabeceras confiables.
 * 5. Zero Trust: si Cloudflare Access está configurado, las cuentas del equipo solo pasan si la petición
 *    trae un token de Access válido (entraron por el sitio del administrador) y del mismo correo.
 */
public class GatewayAuthFilter extends OncePerRequestFilter {

    public static final String HEADER_USER_ID = "X-User-Id";
    public static final String HEADER_USER_EMAIL = "X-User-Email";
    public static final String HEADER_USER_ROLE = "X-User-Role";

    private static final String BEARER_PREFIX = "Bearer ";
    private static final String USER_HEADER_PREFIX = "x-user-";

    private final AccessPolicy accessPolicy;
    private final AuthValidationClient authValidationClient;
    private final CloudflareAccessVerifier access;
    private final boolean mismoCorreo;

    public GatewayAuthFilter(AccessPolicy accessPolicy, AuthValidationClient authValidationClient) {
        this(accessPolicy, authValidationClient, new CloudflareAccessVerifier("", ""), true);
    }

    public GatewayAuthFilter(AccessPolicy accessPolicy, AuthValidationClient authValidationClient,
                             CloudflareAccessVerifier access, boolean mismoCorreo) {
        this.accessPolicy = accessPolicy;
        this.authValidationClient = authValidationClient;
        this.access = access;
        this.mismoCorreo = mismoCorreo;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getServletPath();
        // Solo se protege la API; actuator/health queda fuera.
        return !path.startsWith("/api/");
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        if (HttpMethod.OPTIONS.matches(request.getMethod())) {
            filterChain.doFilter(request, response);
            return;
        }

        if (hasSuspiciousPath(request.getRequestURI())) {
            writeError(response, HttpServletResponse.SC_BAD_REQUEST, "Ruta no válida");
            return;
        }

        String path = request.getServletPath();
        HttpMethod method = HttpMethod.valueOf(request.getMethod().toUpperCase(Locale.ROOT));

        Optional<AccessRule> rule = accessPolicy.findRule(method, path);

        if (rule.isEmpty()) {
            writeError(response, HttpServletResponse.SC_FORBIDDEN, "Ruta no permitida");
            return;
        }

        AuthenticatedUser user = null;

        if (rule.get().level() != AccessRule.AccessLevel.PUBLIC) {
            String token = extractToken(request);
            user = token == null ? null : authValidationClient.validate(token);
        }

        AccessPolicy.Decision decision = accessPolicy.authorize(rule.get(), user, path);

        switch (decision) {
            case UNAUTHENTICATED -> writeError(response, HttpServletResponse.SC_UNAUTHORIZED,
                    "Debe iniciar sesión para acceder a este recurso");
            case FORBIDDEN -> writeError(response, HttpServletResponse.SC_FORBIDDEN,
                    "No tiene permisos para acceder a este recurso");
            case ALLOW -> {
                if (!pasaZeroTrust(request, user)) {
                    writeError(response, HttpServletResponse.SC_FORBIDDEN,
                            "Las cuentas del equipo solo funcionan desde el panel protegido del administrador");
                    return;
                }
                filterChain.doFilter(new TrustedHeadersRequest(request, user), response);
            }
        }
    }

    /** Clientes y rutas públicas pasan igual; las cuentas del equipo necesitan el token de Cloudflare Access. */
    boolean pasaZeroTrust(HttpServletRequest request, AuthenticatedUser user) {
        if (!access.activo() || user == null || !Roles.STAFF.contains(user.rol())) return true;
        return access.verificar(request.getHeader(CloudflareAccessVerifier.HEADER))
                .map(id -> !mismoCorreo || (user.correo() != null && id.correo().equalsIgnoreCase(user.correo())))
                .orElse(false);
    }

    private String extractToken(HttpServletRequest request) {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);

        if (header == null || !header.startsWith(BEARER_PREFIX)) {
            return null;
        }

        String token = header.substring(BEARER_PREFIX.length()).trim();
        return token.isEmpty() ? null : token;
    }

    /**
     * Rechaza rutas con trucos de evasión: parámetros de matriz, barras o puntos codificados.
     */
    static boolean hasSuspiciousPath(String rawUri) {
        if (rawUri == null) {
            return true;
        }

        String lower = rawUri.toLowerCase(Locale.ROOT);

        return lower.contains(";")
                || lower.contains("%2e")
                || lower.contains("%2f")
                || lower.contains("%5c")
                || lower.contains("\\")
                || lower.contains("/../")
                || lower.endsWith("/..");
    }

    private void writeError(HttpServletResponse response, int status, String message) throws IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write("{\"mensaje\":\"%s\",\"estado\":%d}".formatted(message, status));
    }

    /**
     * Envoltorio que oculta las cabeceras X-User-* del cliente y agrega las del usuario validado.
     */
    static class TrustedHeadersRequest extends HttpServletRequestWrapper {

        private final Map<String, String> trustedHeaders = new LinkedHashMap<>();

        TrustedHeadersRequest(HttpServletRequest request, AuthenticatedUser user) {
            super(request);

            if (user != null) {
                trustedHeaders.put(HEADER_USER_ID, user.userId() == null ? "" : String.valueOf(user.userId()));
                trustedHeaders.put(HEADER_USER_EMAIL, user.correo() == null ? "" : user.correo());
                trustedHeaders.put(HEADER_USER_ROLE, user.rol());
            }
        }

        private static boolean isUserHeader(String name) {
            return name != null && name.toLowerCase(Locale.ROOT).startsWith(USER_HEADER_PREFIX);
        }

        private String findTrusted(String name) {
            return trustedHeaders.entrySet().stream()
                    .filter(entry -> entry.getKey().equalsIgnoreCase(name))
                    .map(Map.Entry::getValue)
                    .findFirst()
                    .orElse(null);
        }

        @Override
        public String getHeader(String name) {
            if (isUserHeader(name)) {
                return findTrusted(name);
            }
            return super.getHeader(name);
        }

        @Override
        public Enumeration<String> getHeaders(String name) {
            if (isUserHeader(name)) {
                String value = findTrusted(name);
                return value == null ? Collections.emptyEnumeration() : Collections.enumeration(List.of(value));
            }
            return super.getHeaders(name);
        }

        @Override
        public Enumeration<String> getHeaderNames() {
            List<String> names = Collections.list(super.getHeaderNames()).stream()
                    .filter(name -> !isUserHeader(name))
                    .collect(java.util.stream.Collectors.toCollection(java.util.ArrayList::new));
            names.addAll(trustedHeaders.keySet());
            return Collections.enumeration(names);
        }
    }
}
