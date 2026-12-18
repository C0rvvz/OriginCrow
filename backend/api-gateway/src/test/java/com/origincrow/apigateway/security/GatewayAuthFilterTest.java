package com.origincrow.apigateway.security;

import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.Collections;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.anyString;

class GatewayAuthFilterTest {

    private AuthValidationClient authValidationClient;
    private GatewayAuthFilter filter;

    @BeforeEach
    void setUp() {
        authValidationClient = mock(AuthValidationClient.class);
        filter = new GatewayAuthFilter(new AccessPolicy(), authValidationClient);
    }

    private MockHttpServletRequest request(String method, String path) {
        MockHttpServletRequest request = new MockHttpServletRequest(method, path);
        request.setServletPath(path);
        return request;
    }

    @Test
    @DisplayName("Ruta pública pasa sin validar token y sin cabeceras X-User falsificadas")
    void publicRouteStripsSpoofedHeaders() throws Exception {
        MockHttpServletRequest request = request("GET", "/api/products");
        request.addHeader("X-User-Role", "ADMINISTRADOR");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertThat(response.getStatus()).isEqualTo(200);
        HttpServletRequest forwarded = (HttpServletRequest) chain.getRequest();
        assertThat(forwarded.getHeader("X-User-Role")).isNull();
        assertThat(Collections.list(forwarded.getHeaderNames())).doesNotContain("X-User-Role");
        verify(authValidationClient, never()).validate(anyString());
    }

    @Test
    @DisplayName("Ruta protegida sin token responde 401")
    void protectedRouteWithoutTokenReturns401() throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request("POST", "/api/garment-units"), response, chain);

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(chain.getRequest()).isNull();
    }

    @Test
    @DisplayName("Token revocado o inválido responde 401")
    void invalidTokenReturns401() throws Exception {
        MockHttpServletRequest request = request("GET", "/api/garment-units");
        request.addHeader("Authorization", "Bearer token-revocado");
        when(authValidationClient.validate("token-revocado")).thenReturn(null);
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, new MockFilterChain());

        assertThat(response.getStatus()).isEqualTo(401);
    }

    @Test
    @DisplayName("Cliente que intenta entrar a producción recibe 403")
    void customerGetsForbiddenOnInternalRoute() throws Exception {
        MockHttpServletRequest request = request("GET", "/api/production-steps");
        request.addHeader("Authorization", "Bearer token-cliente");
        when(authValidationClient.validate("token-cliente"))
                .thenReturn(new AuthenticatedUser(7L, "cliente@correo.com", Roles.CLIENTE));
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, new MockFilterChain());

        assertThat(response.getStatus()).isEqualTo(403);
        assertThat(response.getContentAsString()).contains("No tiene permisos");
    }

    @Test
    @DisplayName("Usuario autorizado pasa con cabeceras confiables del usuario validado")
    void allowedRequestCarriesTrustedHeaders() throws Exception {
        MockHttpServletRequest request = request("POST", "/api/garment-units");
        request.addHeader("Authorization", "Bearer token-produccion");
        request.addHeader("X-User-Id", "999");
        when(authValidationClient.validate("token-produccion"))
                .thenReturn(new AuthenticatedUser(2L, "prod@origincrow.co", Roles.PRODUCCION));
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        HttpServletRequest forwarded = (HttpServletRequest) chain.getRequest();
        assertThat(forwarded).isNotNull();
        assertThat(forwarded.getHeader("X-User-Id")).isEqualTo("2");
        assertThat(forwarded.getHeader("x-user-role")).isEqualTo("PRODUCCION");
        assertThat(Collections.list(forwarded.getHeaders("X-User-Id"))).containsExactly("2");
        assertThat(forwarded.getHeader("Authorization")).isEqualTo("Bearer token-produccion");
    }

    @Test
    @DisplayName("Ruta sin regla responde 403")
    void unknownRouteIsDenied() throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request("DELETE", "/api/sales/1"), response, new MockFilterChain());

        assertThat(response.getStatus()).isEqualTo(403);
    }

    @Test
    @DisplayName("Rutas con trucos de evasión responden 400")
    void suspiciousPathsAreRejected() throws Exception {
        MockHttpServletRequest request = request("GET", "/api/products");
        request.setRequestURI("/api/products/..%2Fgarment-units");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, new MockFilterChain());

        assertThat(response.getStatus()).isEqualTo(400);
        assertThat(GatewayAuthFilter.hasSuspiciousPath("/api/public/qr;x=1/abc")).isTrue();
        assertThat(GatewayAuthFilter.hasSuspiciousPath("/api/public/qr/abc")).isFalse();
    }

    @Test
    @DisplayName("Preflight OPTIONS y rutas fuera de /api no se bloquean")
    void optionsAndNonApiPass() throws Exception {
        MockFilterChain chain = new MockFilterChain();
        filter.doFilter(request("OPTIONS", "/api/garment-units"), new MockHttpServletResponse(), chain);
        assertThat(chain.getRequest()).isNotNull();

        MockFilterChain healthChain = new MockFilterChain();
        filter.doFilter(request("GET", "/actuator/health"), new MockHttpServletResponse(), healthChain);
        assertThat(healthChain.getRequest()).isNotNull();
    }
}
