package com.origincrow.authservice.service;

import com.origincrow.authservice.entity.AppUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;

class JwtServiceTest {

    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService();

        ReflectionTestUtils.setField(
                jwtService,
                "jwtSecret",
                "originCrowSecretKeyForJwtDevelopment123456789"
        );

        ReflectionTestUtils.setField(
                jwtService,
                "jwtExpirationMs",
                86400000L
        );
    }

    @Test
    @DisplayName("Debe generar token JWT válido")
    void generateTokenShouldCreateValidToken() {
        AppUser user = buildUser();

        String token = jwtService.generateToken(user, "CLIENTE");

        assertThat(token).isNotBlank();
        assertThat(jwtService.isTokenValid(token)).isTrue();
        assertThat(jwtService.extractCorreo(token)).isEqualTo("cliente@origincrow.com");
        assertThat(jwtService.extractRol(token)).isEqualTo("CLIENTE");
    }

    @Test
    @DisplayName("Debe retornar false cuando el token es inválido")
    void isTokenValidShouldReturnFalseWhenTokenIsInvalid() {
        boolean result = jwtService.isTokenValid("token-invalido");

        assertThat(result).isFalse();
    }

    private AppUser buildUser() {
        AppUser user = new AppUser();
        user.setId(1L);
        user.setNombre("Juan Cliente");
        user.setCorreo("cliente@origincrow.com");
        return user;
    }
}