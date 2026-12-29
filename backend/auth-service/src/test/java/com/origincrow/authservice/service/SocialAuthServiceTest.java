package com.origincrow.authservice.service;

import com.origincrow.authservice.exception.InvalidCredentialsException;
import com.origincrow.authservice.repository.AppUserRepository;
import com.origincrow.authservice.repository.RoleRepository;
import com.origincrow.authservice.repository.UserRoleRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

class SocialAuthServiceTest {

    private final AppUserRepository usuarios = mock(AppUserRepository.class);

    private SocialAuthService servicio(String google, String fbId, String fbSecreto) {
        return new SocialAuthService(usuarios, mock(RoleRepository.class), mock(UserRoleRepository.class), mock(JwtService.class), google, fbId, fbSecreto);
    }

    @Test
    @DisplayName("Sin ids configurados, la configuración pública no muestra proveedores")
    void configuracionVacia() {
        Map<String, Object> c = servicio("", "", "").configuracion();
        assertNull(c.get("google"));
        assertNull(c.get("facebook"));
    }

    @Test
    @DisplayName("Facebook solo se anuncia si también hay secreto, y el secreto nunca sale")
    void facebookNecesitaSecreto() {
        assertNull(servicio("g", "123", "").configuracion().get("facebook"));
        Map<String, Object> c = servicio("g.apps.googleusercontent.com", "123", "secreto").configuracion();
        assertEquals("123", c.get("facebook"));
        assertEquals("g.apps.googleusercontent.com", c.get("google"));
        assertFalse(c.toString().contains("secreto"));
    }

    @Test
    @DisplayName("Sin configurar, entrar con Google o Facebook se rechaza sin tocar la base de datos")
    void rechazaSinConfigurar() {
        SocialAuthService s = servicio("", "", "");
        assertThrows(InvalidCredentialsException.class, () -> s.conGoogle("token"));
        assertThrows(InvalidCredentialsException.class, () -> s.conFacebook("token"));
        verifyNoInteractions(usuarios);
    }
}
