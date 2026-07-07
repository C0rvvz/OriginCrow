package com.origincrow.reportservice.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ReportJwtServiceTest {

    private static final String SECRET = "originCrowSecretKeyForJwtDevelopment123456789";

    private ReportJwtService reportJwtService;

    @BeforeEach
    void setUp() {
        reportJwtService = new ReportJwtService();

        ReflectionTestUtils.setField(reportJwtService, "jwtSecret", SECRET);
        ReflectionTestUtils.setField(reportJwtService, "allowedRoles", "ADMIN,ADMINISTRADOR");
    }

    @Test
    void debePermitirAccesoConRolAdministrador() {
        String token = generateToken(Map.of("rol", "ADMINISTRADOR"));

        boolean result = reportJwtService.hasAdministrativeAccess(token);

        assertThat(result).isTrue();
    }

    @Test
    void debePermitirAccesoConRolAdmin() {
        String token = generateToken(Map.of("rol", "ADMIN"));

        boolean result = reportJwtService.hasAdministrativeAccess(token);

        assertThat(result).isTrue();
    }

    @Test
    void debePermitirAccesoCuandoElRolVieneConPrefijoRole() {
        String token = generateToken(Map.of("rol", "ROLE_ADMINISTRADOR"));

        boolean result = reportJwtService.hasAdministrativeAccess(token);

        assertThat(result).isTrue();
    }

    @Test
    void debeDenegarAccesoConRolCliente() {
        String token = generateToken(Map.of("rol", "CLIENTE"));

        boolean result = reportJwtService.hasAdministrativeAccess(token);

        assertThat(result).isFalse();
    }

    @Test
    void debePermitirAccesoCuandoRolesVienenComoLista() {
        String token = generateToken(Map.of("roles", List.of("CLIENTE", "ADMINISTRADOR")));

        boolean result = reportJwtService.hasAdministrativeAccess(token);

        assertThat(result).isTrue();
    }

    @Test
    void debePermitirAccesoCuandoAuthoritiesVienenComoMapa() {
        String token = generateToken(Map.of(
                "authorities",
                List.of(
                        Map.of("authority", "ROLE_ADMINISTRADOR")
                )
        ));

        boolean result = reportJwtService.hasAdministrativeAccess(token);

        assertThat(result).isTrue();
    }

    @Test
    void debeDenegarAccesoCuandoNoHayRoles() {
        String token = generateToken(Map.of("nombre", "Usuario sin rol"));

        boolean result = reportJwtService.hasAdministrativeAccess(token);

        assertThat(result).isFalse();
    }

    @Test
    void debeLanzarExcepcionConTokenInvalido() {
        assertThrows(Exception.class, () ->
                reportJwtService.hasAdministrativeAccess("token-invalido")
        );
    }

    private String generateToken(Map<String, Object> claims) {
        SecretKey key = Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));

        return Jwts.builder()
                .claims(claims)
                .signWith(key)
                .compact();
    }
}