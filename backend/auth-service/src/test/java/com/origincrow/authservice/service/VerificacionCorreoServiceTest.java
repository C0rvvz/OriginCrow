package com.origincrow.authservice.service;

import com.origincrow.authservice.entity.AppUser;
import com.origincrow.authservice.entity.EmailVerificationToken;
import com.origincrow.authservice.exception.BusinessException;
import com.origincrow.authservice.exception.EmailAlreadyExistsException;
import com.origincrow.authservice.exception.InvalidCredentialsException;
import com.origincrow.authservice.repository.AppUserRepository;
import com.origincrow.authservice.repository.EmailVerificationTokenRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class VerificacionCorreoServiceTest {

    private AppUserRepository usuarios;
    private EmailVerificationTokenRepository tokens;
    private CorreoService correo;
    private VerificacionCorreoService servicio;
    private AppUser user;

    @BeforeEach
    void preparar() {
        usuarios = mock(AppUserRepository.class);
        tokens = mock(EmailVerificationTokenRepository.class);
        correo = mock(CorreoService.class);
        servicio = new VerificacionCorreoService(usuarios, tokens, correo, "https://tienda.ejemplo.com/");
        user = new AppUser();
        user.setId(5L);
        user.setNombre("Juan Diego");
        user.setCorreo("juan@correo.com");
        user.setEstado("ACTIVO");
        user.setCorreoVerificado(false);
        user.setPasswordHash(new BCryptPasswordEncoder().encode("clave-segura"));
        when(tokens.findByUser_IdAndUsadoIsNull(5L)).thenReturn(List.of());
        when(usuarios.save(any(AppUser.class))).thenAnswer(i -> i.getArgument(0));
    }

    private String enlaceEnviado() {
        ArgumentCaptor<String> texto = ArgumentCaptor.forClass(String.class);
        verify(correo, atLeastOnce()).enviar(any(), any(), any(), any(), texto.capture());
        return texto.getValue().lines().filter(l -> l.startsWith("https://")).findFirst().orElseThrow();
    }

    @Test
    @DisplayName("Manda un enlace a /verificar-correo y guarda solo el hash, válido 24 horas")
    void enviarGuardaHash() {
        servicio.enviar(user);
        ArgumentCaptor<EmailVerificationToken> t = ArgumentCaptor.forClass(EmailVerificationToken.class);
        verify(tokens).save(t.capture());
        String enlace = enlaceEnviado();
        assertTrue(enlace.startsWith("https://tienda.ejemplo.com/verificar-correo?token="));
        String token = enlace.substring(enlace.indexOf("token=") + 6);
        assertEquals(PasswordService.hash(token), t.getValue().getTokenHash());
        assertTrue(t.getValue().getExpira().isAfter(LocalDateTime.now().plusHours(23)));
    }

    @Test
    @DisplayName("El enlace confirma la cuenta una sola vez")
    void verificarUnaVez() {
        EmailVerificationToken t = new EmailVerificationToken();
        t.setUser(user);
        t.setCreado(LocalDateTime.now());
        t.setExpira(LocalDateTime.now().plusHours(1));
        when(tokens.findByTokenHash(PasswordService.hash("abc"))).thenReturn(Optional.of(t));
        AppUser r = servicio.verificar("abc");
        assertTrue(r.getCorreoVerificado());
        assertNotNull(t.getUsado());
        BusinessException e = assertThrows(BusinessException.class, () -> servicio.verificar("abc"));
        assertTrue(e.getMessage().contains("ya está confirmado"));
    }

    @Test
    @DisplayName("Un enlace vencido o inventado no sirve")
    void vencidoOInventado() {
        EmailVerificationToken t = new EmailVerificationToken();
        t.setUser(user);
        t.setCreado(LocalDateTime.now().minusHours(25));
        t.setExpira(LocalDateTime.now().minusHours(1));
        when(tokens.findByTokenHash(PasswordService.hash("viejo"))).thenReturn(Optional.of(t));
        assertThrows(BusinessException.class, () -> servicio.verificar("viejo"));
        assertThrows(BusinessException.class, () -> servicio.verificar("inventado"));
        assertFalse(user.getCorreoVerificado());
    }

    @Test
    @DisplayName("Reenviar no revela si el correo existe y respeta el límite de un envío por minuto")
    void reenviarConLimites() {
        when(usuarios.findByCorreo(any())).thenReturn(Optional.empty());
        servicio.reenviar("nadie@correo.com");
        verifyNoInteractions(correo);

        when(usuarios.findByCorreo("juan@correo.com")).thenReturn(Optional.of(user));
        EmailVerificationToken reciente = new EmailVerificationToken();
        reciente.setCreado(LocalDateTime.now().minusSeconds(10));
        when(tokens.findFirstByUser_IdOrderByCreadoDesc(5L)).thenReturn(Optional.of(reciente));
        servicio.reenviar("Juan@Correo.com");
        verifyNoInteractions(correo);

        reciente.setCreado(LocalDateTime.now().minusMinutes(2));
        servicio.reenviar("juan@correo.com");
        verify(correo).enviar(eq("juan@correo.com"), any(), any(), any(), any());

        when(tokens.countByUser_IdAndCreadoAfter(eq(5L), any())).thenReturn(3L);
        servicio.reenviar("juan@correo.com");
        verify(correo, times(1)).enviar(any(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("Una cuenta ya confirmada no recibe más enlaces")
    void reenviarYaVerificada() {
        user.setCorreoVerificado(true);
        when(usuarios.findByCorreo("juan@correo.com")).thenReturn(Optional.of(user));
        servicio.reenviar("juan@correo.com");
        verifyNoInteractions(correo);
    }

    @Test
    @DisplayName("Cambiar el correo pide la contraseña, rechaza correos con cuenta y manda el enlace a la dirección nueva")
    void cambiarCorreo() {
        when(usuarios.findByCorreo("juan@correo.com")).thenReturn(Optional.of(user));
        assertThrows(InvalidCredentialsException.class, () -> servicio.cambiarCorreo("juan@correo.com", "mala", "nuevo@correo.com"));
        when(usuarios.existsByCorreo("tomado@correo.com")).thenReturn(true);
        assertThrows(EmailAlreadyExistsException.class, () -> servicio.cambiarCorreo("juan@correo.com", "clave-segura", "tomado@correo.com"));
        String nuevo = servicio.cambiarCorreo("juan@correo.com", "clave-segura", " Nuevo@Correo.com ");
        assertEquals("nuevo@correo.com", nuevo);
        assertEquals("nuevo@correo.com", user.getCorreo());
        verify(correo).enviar(eq("nuevo@correo.com"), any(), any(), any(), any());
    }

    @Test
    @DisplayName("Las cuentas antiguas o creadas por el equipo cuentan como confirmadas")
    void cuentasAntiguas() {
        AppUser vieja = new AppUser();
        assertTrue(VerificacionCorreoService.verificado(vieja));
        vieja.setCorreoVerificado(false);
        assertFalse(VerificacionCorreoService.verificado(vieja));
    }
}
