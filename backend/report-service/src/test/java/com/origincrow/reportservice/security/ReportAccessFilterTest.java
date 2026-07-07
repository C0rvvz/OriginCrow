package com.origincrow.reportservice.security;

import jakarta.servlet.ServletException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class ReportAccessFilterTest {

    private ReportJwtService reportJwtService;
    private ReportAccessFilter reportAccessFilter;

    @BeforeEach
    void setUp() {
        reportJwtService = mock(ReportJwtService.class);
        reportAccessFilter = new ReportAccessFilter(reportJwtService);
    }

    @Test
    void noDebeFiltrarRutasQueNoSonAdministrativas() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/api/public/qr/ABC");

        boolean result = reportAccessFilter.shouldNotFilter(request);

        assertThat(result).isTrue();
    }

    @Test
    void debeFiltrarRutasAdministrativas() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/api/reports/summary");

        boolean result = reportAccessFilter.shouldNotFilter(request);

        assertThat(result).isFalse();
    }

    @Test
    void debePermitirPeticionOptions() throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest("OPTIONS", "/api/reports/summary");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain filterChain = new MockFilterChain();

        reportAccessFilter.doFilterInternal(request, response, filterChain);

        assertThat(filterChain.getRequest()).isNotNull();
    }

    @Test
    void debeResponder401CuandoNoHayHeaderAuthorization() throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/reports/summary");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain filterChain = new MockFilterChain();

        reportAccessFilter.doFilterInternal(request, response, filterChain);

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentAsString()).contains("Token de autorización requerido");
    }

    @Test
    void debeResponder401CuandoAuthorizationNoEsBearer() throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/reports/summary");
        request.addHeader("Authorization", "Basic abc123");

        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain filterChain = new MockFilterChain();

        reportAccessFilter.doFilterInternal(request, response, filterChain);

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentAsString()).contains("Token de autorización requerido");
    }

    @Test
    void debeResponder403CuandoNoTieneRolAdministrativo() throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/reports/summary");
        request.addHeader("Authorization", "Bearer token-cliente");

        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain filterChain = new MockFilterChain();

        when(reportJwtService.hasAdministrativeAccess("token-cliente")).thenReturn(false);

        reportAccessFilter.doFilterInternal(request, response, filterChain);

        assertThat(response.getStatus()).isEqualTo(403);
        assertThat(response.getContentAsString()).contains("No tiene permisos");
    }

    @Test
    void debePermitirCuandoTieneRolAdministrativo() throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/reports/summary");
        request.addHeader("Authorization", "Bearer token-admin");

        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain filterChain = new MockFilterChain();

        when(reportJwtService.hasAdministrativeAccess("token-admin")).thenReturn(true);

        reportAccessFilter.doFilterInternal(request, response, filterChain);

        assertThat(filterChain.getRequest()).isNotNull();
        assertThat(response.getStatus()).isEqualTo(200);
    }

    @Test
    void debeResponder401CuandoTokenEsInvalido() throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/reports/summary");
        request.addHeader("Authorization", "Bearer token-invalido");

        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain filterChain = new MockFilterChain();

        when(reportJwtService.hasAdministrativeAccess("token-invalido"))
                .thenThrow(new RuntimeException("Token inválido"));

        reportAccessFilter.doFilterInternal(request, response, filterChain);

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentAsString()).contains("Token inválido o expirado");
    }
}