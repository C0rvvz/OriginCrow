package com.origincrow.authservice.service;

import com.origincrow.authservice.entity.AppUser;
import com.origincrow.authservice.entity.SecurityEvent;
import com.origincrow.authservice.exception.ResourceNotFoundException;
import com.origincrow.authservice.repository.AppUserRepository;
import com.origincrow.authservice.repository.SecurityEventRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayDeque;
import java.util.Date;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Freno a quien prueba contraseñas, registro de accesos y control de sesiones.
 * - 5 intentos fallidos en 15 minutos bloquean esa cuenta 15 minutos (además del límite por IP de nginx).
 * - Las cuentas del equipo tienen una sola sesión: entrar en otro lado cierra la anterior.
 */
@Service
public class SeguridadService {

    public static final int MAX_FALLOS = 5;
    public static final Duration VENTANA = Duration.ofMinutes(15);
    public static final Duration BLOQUEO = Duration.ofMinutes(15);
    private static final Duration RETENCION = Duration.ofDays(90);

    private final SecurityEventRepository eventos;
    private final AppUserRepository usuarios;
    private final Map<String, Deque<Instant>> fallos = new ConcurrentHashMap<>();
    private final Map<String, Instant> bloqueados = new ConcurrentHashMap<>();
    private volatile LocalDateTime ultimaLimpieza = LocalDateTime.MIN;

    public SeguridadService(SecurityEventRepository eventos, AppUserRepository usuarios) {
        this.eventos = eventos;
        this.usuarios = usuarios;
    }

    private static String clave(String correo) {
        return correo == null ? "" : correo.trim().toLowerCase(Locale.ROOT);
    }

    /** Minutos que faltan si la cuenta está bloqueada; 0 si puede intentar. */
    public long minutosBloqueo(String correo) {
        Instant hasta = bloqueados.get(clave(correo));
        if (hasta == null) return 0;
        long seg = Duration.between(Instant.now(), hasta).getSeconds();
        if (seg <= 0) { bloqueados.remove(clave(correo)); return 0; }
        return Math.max(1, (seg + 59) / 60);
    }

    /** Anota un fallo; devuelve true si con este la cuenta quedó bloqueada. */
    public boolean fallo(String correo) {
        String k = clave(correo);
        Instant ahora = Instant.now();
        Deque<Instant> lista = fallos.computeIfAbsent(k, x -> new ArrayDeque<>());
        synchronized (lista) {
            while (!lista.isEmpty() && lista.peekFirst().isBefore(ahora.minus(VENTANA))) lista.pollFirst();
            lista.addLast(ahora);
            if (lista.size() >= MAX_FALLOS) {
                lista.clear();
                bloqueados.put(k, ahora.plus(BLOQUEO));
                return true;
            }
        }
        return false;
    }

    public void exito(String correo) {
        fallos.remove(clave(correo));
        bloqueados.remove(clave(correo));
    }

    /** Las cuentas del equipo solo pueden tener una sesión: los tokens anteriores a este dejan de servir. */
    @Transactional
    public void sesionUnica(String correo, String rol, Date emitido) {
        if ("CLIENTE".equals(rol) || emitido == null) return;
        usuarios.findByCorreo(clave(correo)).ifPresent(u -> {
            u.setSesionesDesde(LocalDateTime.ofInstant(emitido.toInstant(), ZoneId.systemDefault()));
            usuarios.save(u);
        });
    }

    /** El administrador cierra todas las sesiones de una persona (por ejemplo si perdió el celular). */
    @Transactional
    public AppUser cerrarSesiones(Long userId) {
        AppUser u = usuarios.findById(userId).orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado"));
        u.setSesionesDesde(LocalDateTime.now());
        return usuarios.save(u);
    }

    @Transactional
    public void registrar(String tipo, String correo, HttpServletRequest req, String detalle) {
        SecurityEvent e = new SecurityEvent();
        e.setFecha(LocalDateTime.now());
        e.setTipo(tipo);
        e.setCorreo(correo == null ? null : recortar(clave(correo), 160));
        e.setIp(req == null ? null : recortar(ipDe(req), 64));
        e.setNavegador(req == null ? null : recortar(req.getHeader("User-Agent"), 200));
        e.setDetalle(recortar(detalle, 200));
        eventos.save(e);
        if (ultimaLimpieza.isBefore(LocalDateTime.now().minusDays(1))) {
            ultimaLimpieza = LocalDateTime.now();
            eventos.deleteByFechaBefore(LocalDateTime.now().minus(RETENCION));
        }
    }

    public List<SecurityEvent> recientes(int cantidad) {
        return eventos.findAllByOrderByFechaDesc(PageRequest.of(0, Math.max(1, Math.min(cantidad, 500))));
    }

    /** IP del visitante: nginx la pone en X-Real-IP (la de Cloudflare); si no, la conexión directa. */
    public static String ipDe(HttpServletRequest req) {
        String real = req.getHeader("X-Real-IP");
        if (real != null && !real.isBlank()) return real.trim();
        String fwd = req.getHeader("X-Forwarded-For");
        if (fwd != null && !fwd.isBlank()) return fwd.split(",")[0].trim();
        return req.getRemoteAddr();
    }

    private static String recortar(String s, int max) {
        if (s == null) return null;
        String limpio = s.replaceAll("[\\r\\n\\t]", " ");
        return limpio.length() > max ? limpio.substring(0, max) : limpio;
    }
}
