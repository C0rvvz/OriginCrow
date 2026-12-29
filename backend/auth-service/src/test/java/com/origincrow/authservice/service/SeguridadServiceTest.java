package com.origincrow.authservice.service;

import com.origincrow.authservice.entity.AppUser;
import com.origincrow.authservice.repository.AppUserRepository;
import com.origincrow.authservice.repository.SecurityEventRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import java.util.Date;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class SeguridadServiceTest {

    private final SecurityEventRepository eventos = mock(SecurityEventRepository.class);
    private final AppUserRepository usuarios = mock(AppUserRepository.class);
    private final SeguridadService s = new SeguridadService(eventos, usuarios);

    @Test
    @DisplayName("El quinto intento fallido bloquea la cuenta y un acierto no la desbloquea antes de tiempo desde fuera")
    void bloqueoTrasCincoFallos() {
        for (int i = 0; i < 4; i++) assertFalse(s.fallo("Ana@Correo.com"));
        assertEquals(0, s.minutosBloqueo("ana@correo.com"));
        assertTrue(s.fallo("ana@correo.com"));
        assertTrue(s.minutosBloqueo("ANA@correo.com") >= 14);
        assertEquals(0, s.minutosBloqueo("otra@correo.com"), "solo se bloquea esa cuenta");
    }

    @Test
    @DisplayName("Un inicio correcto borra los fallos acumulados")
    void exitoLimpia() {
        for (int i = 0; i < 4; i++) s.fallo("ana@correo.com");
        s.exito("ana@correo.com");
        assertFalse(s.fallo("ana@correo.com"));
    }

    @Test
    @DisplayName("Sesión única: solo para cuentas del equipo")
    void sesionUnica() {
        AppUser u = new AppUser();
        when(usuarios.findByCorreo("equipo@oc.com")).thenReturn(Optional.of(u));
        s.sesionUnica("cliente@oc.com", "CLIENTE", new Date());
        verify(usuarios, never()).findByCorreo("cliente@oc.com");
        s.sesionUnica("equipo@oc.com", "ADMINISTRADOR", new Date());
        assertNotNull(u.getSesionesDesde());
    }

    @Test
    @DisplayName("El registro toma la IP real de nginx y limpia saltos de línea (no se pueden falsear filas)")
    void registroLimpio() {
        MockHttpServletRequest req = new MockHttpServletRequest();
        req.addHeader("X-Real-IP", "181.50.1.2");
        req.addHeader("User-Agent", "Mozilla\r\nFALSO LOGIN admin");
        s.registrar("LOGIN", "Ana@Correo.com", req, null);
        verify(eventos).save(argThat(e -> "181.50.1.2".equals(e.getIp())
                && !e.getNavegador().contains("\n") && "ana@correo.com".equals(e.getCorreo())));
    }

    private static <T> T argThat(org.mockito.ArgumentMatcher<T> m) {
        return org.mockito.ArgumentMatchers.argThat(m);
    }
}
