package com.origincrow.reportservice.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withUnauthorizedRequest;

class ReportJwtServiceTest {

    private static final String AUTH_URL = "http://auth-service";

    private MockRestServiceServer mockServer;
    private ReportJwtService reportJwtService;

    @BeforeEach
    void setUp() {
        RestClient.Builder restClientBuilder = RestClient.builder();

        mockServer = MockRestServiceServer
                .bindTo(restClientBuilder)
                .build();

        reportJwtService = new ReportJwtService(restClientBuilder);

        ReflectionTestUtils.setField(reportJwtService, "authServiceUrl", AUTH_URL);
        ReflectionTestUtils.setField(reportJwtService, "allowedRoles", "ADMIN,ADMINISTRADOR");
    }

    @Test
    void debePermitirAccesoConRolAdministrador() {
        mockServer.expect(requestTo(AUTH_URL + "/api/auth/validate"))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer token-admin"))
                .andRespond(withSuccess("""
                        {
                          "valid": true,
                          "correo": "admin@origincrow.com",
                          "rol": "ADMINISTRADOR",
                          "estado": 200
                        }
                        """, MediaType.APPLICATION_JSON));

        boolean result = reportJwtService.hasAdministrativeAccess("token-admin");

        assertThat(result).isTrue();

        mockServer.verify();
    }

    @Test
    void debePermitirAccesoConRolAdmin() {
        mockServer.expect(requestTo(AUTH_URL + "/api/auth/validate"))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer token-admin"))
                .andRespond(withSuccess("""
                        {
                          "valid": true,
                          "correo": "admin@origincrow.com",
                          "rol": "ADMIN",
                          "estado": 200
                        }
                        """, MediaType.APPLICATION_JSON));

        boolean result = reportJwtService.hasAdministrativeAccess("token-admin");

        assertThat(result).isTrue();

        mockServer.verify();
    }

    @Test
    void debePermitirAccesoConPrefijoRole() {
        mockServer.expect(requestTo(AUTH_URL + "/api/auth/validate"))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer token-admin"))
                .andRespond(withSuccess("""
                        {
                          "valid": true,
                          "correo": "admin@origincrow.com",
                          "rol": "ROLE_ADMINISTRADOR",
                          "estado": 200
                        }
                        """, MediaType.APPLICATION_JSON));

        boolean result = reportJwtService.hasAdministrativeAccess("token-admin");

        assertThat(result).isTrue();

        mockServer.verify();
    }

    @Test
    void debeDenegarAccesoConRolCliente() {
        mockServer.expect(requestTo(AUTH_URL + "/api/auth/validate"))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer token-cliente"))
                .andRespond(withSuccess("""
                        {
                          "valid": true,
                          "correo": "cliente@origincrow.com",
                          "rol": "CLIENTE",
                          "estado": 200
                        }
                        """, MediaType.APPLICATION_JSON));

        boolean result = reportJwtService.hasAdministrativeAccess("token-cliente");

        assertThat(result).isFalse();

        mockServer.verify();
    }

    @Test
    void debeLanzarExcepcionCuandoTokenEstaRevocado() {
        mockServer.expect(requestTo(AUTH_URL + "/api/auth/validate"))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer token-revocado"))
                .andRespond(withUnauthorizedRequest());

        assertThrows(IllegalArgumentException.class, () ->
                reportJwtService.hasAdministrativeAccess("token-revocado")
        );

        mockServer.verify();
    }
}