package com.origincrow.authservice.controller;

import com.origincrow.authservice.entity.AppUser;
import com.origincrow.authservice.entity.SecurityEvent;
import com.origincrow.authservice.service.SeguridadService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** Vista de seguridad para el administrador: accesos recientes y cierre de sesiones. */
@RestController
@RequiredArgsConstructor
public class SeguridadController {

    private final SeguridadService seguridad;

    @GetMapping("/api/auth/security/events")
    public ResponseEntity<List<Map<String, Object>>> eventos(@RequestParam(defaultValue = "150") int limite) {
        return ResponseEntity.ok(seguridad.recientes(limite).stream().map(SeguridadController::vista).toList());
    }

    @PostMapping("/api/auth/users/{id}/cerrar-sesiones")
    public ResponseEntity<Map<String, Object>> cerrarSesiones(@PathVariable Long id, Authentication auth, HttpServletRequest http) {
        AppUser u = seguridad.cerrarSesiones(id);
        seguridad.registrar("SESIONES_CERRADAS", u.getCorreo(), http, "Por " + auth.getName());
        return ResponseEntity.ok(Map.of("mensaje", "Se cerraron todas las sesiones de " + u.getNombre() + ".", "estado", 200));
    }

    private static Map<String, Object> vista(SecurityEvent e) {
        return Map.of(
                "id", e.getId(),
                "fecha", e.getFecha().toString(),
                "tipo", e.getTipo(),
                "correo", e.getCorreo() == null ? "" : e.getCorreo(),
                "ip", e.getIp() == null ? "" : e.getIp(),
                "navegador", e.getNavegador() == null ? "" : e.getNavegador(),
                "detalle", e.getDetalle() == null ? "" : e.getDetalle());
    }
}
