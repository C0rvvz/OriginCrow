package com.origincrow.authservice.service;

import com.origincrow.authservice.entity.AppUser;
import com.origincrow.authservice.entity.RevokedToken;
import com.origincrow.authservice.repository.RevokedTokenRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

class JwtServiceTest {

    private static final String JWT_SECRET = "originCrowSecretKeyForJwtDevelopment123456789";

    private RevokedTokenRepository revokedTokenRepository;
    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        revokedTokenRepository = mock(RevokedTokenRepository.class);
        jwtService = new JwtService(revokedTokenRepository);

        ReflectionTestUtils.setField(jwtService, "jwtSecret", JWT_SECRET);
        ReflectionTestUtils.setField(jwtService, "jwtExpirationMs", 86400000L);
    }

    @Test
    void debeGenerarTokenConCorreoYRol() {
        AppUser user = new AppUser();
        user.setId(1L);
        user.setNombre("Admin Origin");
        user.setCorreo("admin@origincrow.com");

        when(revokedTokenRepository.existsByTokenHash(anyString())).thenReturn(false);

        String token = jwtService.generateToken(user, "ADMINISTRADOR");

        assertThat(token).isNotBlank();
        assertThat(jwtService.extractCorreo(token)).isEqualTo("admin@origincrow.com");
        assertThat(jwtService.extractRol(token)).isEqualTo("ADMINISTRADOR");
        assertThat(jwtService.extractUserId(token)).isEqualTo(1L);
        assertThat(jwtService.isTokenValid(token)).isTrue();
    }

    @Test
    void debeRetornarFalseCuandoElTokenEsInvalido() {
        boolean result = jwtService.isTokenValid("token-invalido");

        assertThat(result).isFalse();
    }

    @Test
    void debeRetornarFalseCuandoElTokenEstaRevocado() {
        AppUser user = new AppUser();
        user.setId(1L);
        user.setNombre("Admin Origin");
        user.setCorreo("admin@origincrow.com");

        String token = jwtService.generateToken(user, "ADMINISTRADOR");

        when(revokedTokenRepository.existsByTokenHash(anyString())).thenReturn(true);

        boolean result = jwtService.isTokenValid(token);

        assertThat(result).isFalse();
    }

    @Test
    void debeRevocarTokenValido() {
        AppUser user = new AppUser();
        user.setId(1L);
        user.setNombre("Admin Origin");
        user.setCorreo("admin@origincrow.com");

        String token = jwtService.generateToken(user, "ADMINISTRADOR");

        when(revokedTokenRepository.existsByTokenHash(anyString())).thenReturn(false);

        jwtService.revokeToken(token);

        verify(revokedTokenRepository).save(argThat((RevokedToken revokedToken) ->
                revokedToken.getTokenHash() != null
                        && revokedToken.getTokenHash().length() == 64
                        && revokedToken.getCorreo().equals("admin@origincrow.com")
                        && revokedToken.getFechaRevocacion() != null
                        && revokedToken.getFechaExpiracion() != null
        ));
    }

    @Test
    void noDebeGuardarTokenSiYaEstabaRevocado() {
        AppUser user = new AppUser();
        user.setId(1L);
        user.setNombre("Admin Origin");
        user.setCorreo("admin@origincrow.com");

        String token = jwtService.generateToken(user, "ADMINISTRADOR");

        when(revokedTokenRepository.existsByTokenHash(anyString())).thenReturn(true);

        jwtService.revokeToken(token);

        verify(revokedTokenRepository, never()).save(any());
    }

    @Test
    void debeLanzarErrorAlRevocarTokenInvalido() {
        assertThrows(IllegalArgumentException.class, () ->
                jwtService.revokeToken("token-invalido")
        );

        verify(revokedTokenRepository, never()).save(any());
    }
}