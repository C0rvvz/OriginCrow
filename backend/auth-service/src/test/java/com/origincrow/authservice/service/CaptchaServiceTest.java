package com.origincrow.authservice.service;

import com.origincrow.authservice.exception.CaptchaException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.ResourceAccessException;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class CaptchaServiceTest {

    /** Cloudflare simulado: responde lo que le digamos, sin red. */
    static class Simulado extends CaptchaService {
        Map<?, ?> respuesta;
        RuntimeException falla;
        String ultimoToken;

        Simulado() {
            super("clave-del-sitio", "clave-secreta", "http://no-se-usa");
        }

        @Override
        protected Map<?, ?> consultar(String token, String ip) {
            ultimoToken = token;
            if (falla != null) throw falla;
            return respuesta;
        }
    }

    @Test
    @DisplayName("Sin claves queda apagada y no pide nada")
    void apagada() {
        CaptchaService c = new CaptchaService("", "", "x");
        assertFalse(c.activo());
        assertNull(c.siteKeyPublica());
        assertDoesNotThrow(() -> c.validar(null, "1.2.3.4"));
    }

    @Test
    @DisplayName("Con claves exige el token y solo deja pasar lo que Cloudflare aprueba")
    void exigeToken() {
        Simulado c = new Simulado();
        assertEquals("clave-del-sitio", c.siteKeyPublica());
        assertThrows(CaptchaException.class, () -> c.validar(null, null));
        assertThrows(CaptchaException.class, () -> c.validar("  ", null));
        assertNull(c.ultimoToken, "sin token ni siquiera consulta");
        c.respuesta = Map.of("success", false, "error-codes", List.of("timeout-or-duplicate"));
        assertThrows(CaptchaException.class, () -> c.validar("token-usado", "1.2.3.4"));
        c.respuesta = Map.of("success", true);
        assertDoesNotThrow(() -> c.validar("token-bueno", "1.2.3.4"));
    }

    @Test
    @DisplayName("Si no se puede consultar a Cloudflare, no deja pasar")
    void fallaCerrada() {
        Simulado c = new Simulado();
        c.falla = new ResourceAccessException("sin red");
        CaptchaException e = assertThrows(CaptchaException.class, () -> c.validar("token", null));
        assertTrue(e.getMessage().contains("No pudimos comprobar"));
    }
}
