package com.origincrow.authservice.service;

import com.origincrow.authservice.entity.AppUser;
import com.origincrow.authservice.entity.PasswordResetToken;
import com.origincrow.authservice.exception.BusinessException;
import com.origincrow.authservice.repository.AppUserRepository;
import com.origincrow.authservice.repository.PasswordResetTokenRepository;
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

class PasswordServiceTest {

    private AppUserRepository usuarios;
    private PasswordResetTokenRepository tokens;
    private CorreoService correo;
    private PasswordService servicio;
    private AppUser user;

    @BeforeEach
    void preparar() {
        usuarios = mock(AppUserRepository.class);
        tokens = mock(PasswordResetTokenRepository.class);
        correo = mock(CorreoService.class);
        servicio = new PasswordService(usuarios, tokens, correo, "https://tienda.ejemplo.com/");
        user = new AppUser();
        user.setId(7L);
        user.setNombre("Ana Pérez");
        user.setCorreo("ana@correo.com");
        user.setEstado("ACTIVO");
        user.setPasswordHash(new BCryptPasswordEncoder().encode("clave-vieja"));
        when(tokens.findByUser_IdAndUsadoIsNull(7L)).thenReturn(List.of());
    }

    @Test
    @DisplayName("Con cuenta activa guarda solo el hash y manda un enlace a /recuperar")
    void solicitarEnviaEnlace() {
        when(usuarios.findByCorreo("ana@correo.com")).thenReturn(Optional.of(user));
        servicio.solicitar("  Ana@Correo.com ");
        ArgumentCaptor<PasswordResetToken> t = ArgumentCaptor.forClass(PasswordResetToken.class);
        verify(tokens).save(t.capture());
        ArgumentCaptor<String> texto = ArgumentCaptor.forClass(String.class);
        verify(correo).enviar(eq("ana@correo.com"), any(), any(), any(), texto.capture());
        String enlace = texto.getValue().lines().filter(l -> l.startsWith("https://")).findFirst().orElseThrow();
        assertTrue(enlace.startsWith("https://tienda.ejemplo.com/recuperar?token="));
        String token = enlace.substring(enlace.indexOf("token=") + 6);
        assertEquals(PasswordService.hash(token), t.getValue().getTokenHash());
        assertNotEquals(token, t.getValue().getTokenHash());
        assertTrue(t.getValue().getExpira().isAfter(LocalDateTime.now().plusMinutes(29)));
    }

    @Test
    @DisplayName("Si el correo no existe no hace nada (y no lo revela)")
    void solicitarSinCuenta() {
        when(usuarios.findByCorreo(any())).thenReturn(Optional.empty());
        servicio.solicitar("nadie@correo.com");
        verifyNoInteractions(correo);
        verify(tokens, never()).save(any());
    }

    @Test
    @DisplayName("Más de 3 pedidos en una hora no mandan más correos")
    void limitePorHora() {
        when(usuarios.findByCorreo("ana@correo.com")).thenReturn(Optional.of(user));
        when(tokens.countByUser_IdAndCreadoAfter(eq(7L), any())).thenReturn(3L);
        servicio.solicitar("ana@correo.com");
        verifyNoInteractions(correo);
    }

    @Test
    @DisplayName("Restablecer cambia la clave, marca el enlace usado y cierra sesiones anteriores")
    void restablecer() {
        PasswordResetToken t = token(LocalDateTime.now().plusMinutes(10), null);
        when(tokens.findByTokenHash(PasswordService.hash("abc"))).thenReturn(Optional.of(t));
        servicio.restablecer("abc", "clave-nueva-1");
        assertTrue(new BCryptPasswordEncoder().matches("clave-nueva-1", user.getPasswordHash()));
        assertNotNull(t.getUsado());
        assertNotNull(user.getPasswordCambiada());
    }

    @Test
    @DisplayName("Un enlace vencido o ya usado se rechaza")
    void enlaceVencidoOUsado() {
        when(tokens.findByTokenHash(PasswordService.hash("viejo"))).thenReturn(Optional.of(token(LocalDateTime.now().minusMinutes(1), null)));
        when(tokens.findByTokenHash(PasswordService.hash("usado"))).thenReturn(Optional.of(token(LocalDateTime.now().plusMinutes(5), LocalDateTime.now())));
        assertThrows(BusinessException.class, () -> servicio.restablecer("viejo", "clave-nueva-1"));
        assertThrows(BusinessException.class, () -> servicio.restablecer("usado", "clave-nueva-1"));
        assertThrows(BusinessException.class, () -> servicio.restablecer("inventado", "clave-nueva-1"));
    }

    @Test
    @DisplayName("Cambiar pide la contraseña actual correcta y una distinta")
    void cambiar() {
        when(usuarios.findByCorreo("ana@correo.com")).thenReturn(Optional.of(user));
        assertThrows(BusinessException.class, () -> servicio.cambiar("ana@correo.com", "otra", "clave-nueva-1"));
        assertThrows(BusinessException.class, () -> servicio.cambiar("ana@correo.com", "clave-vieja", "clave-vieja"));
        assertSame(user, servicio.cambiar("ana@correo.com", "clave-vieja", "clave-nueva-1"));
        assertTrue(new BCryptPasswordEncoder().matches("clave-nueva-1", user.getPasswordHash()));
    }

    @Test
    @DisplayName("Pedir el enlace tarda lo mismo exista o no la cuenta")
    void tiempoParejo() {
        PasswordService conMinimo = new PasswordService(usuarios, tokens, correo, "https://tienda.ejemplo.com", 250);
        when(usuarios.findByCorreo("nadie@correo.com")).thenReturn(Optional.empty());
        long inicio = System.nanoTime();
        conMinimo.solicitar("nadie@correo.com");
        conMinimo.igualarTiempo(inicio);
        long ms = (System.nanoTime() - inicio) / 1_000_000;
        assertTrue(ms >= 245, "respondió en " + ms + " ms");
        verifyNoInteractions(correo);

        // si ya pasó el mínimo, no espera más
        long otro = System.nanoTime() - 400_000_000L;
        long antes = System.nanoTime();
        conMinimo.igualarTiempo(otro);
        assertTrue((System.nanoTime() - antes) / 1_000_000 < 50);
    }

    private PasswordResetToken token(LocalDateTime expira, LocalDateTime usado) {
        PasswordResetToken t = new PasswordResetToken();
        t.setUser(user);
        t.setExpira(expira);
        t.setUsado(usado);
        t.setCreado(LocalDateTime.now().minusMinutes(5));
        return t;
    }
}
