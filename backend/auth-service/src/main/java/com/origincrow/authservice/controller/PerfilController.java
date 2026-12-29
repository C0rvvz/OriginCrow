package com.origincrow.authservice.controller;

import com.origincrow.authservice.dto.ActividadResponse;
import com.origincrow.authservice.dto.AuthResponse;
import com.origincrow.authservice.dto.DireccionRequest;
import com.origincrow.authservice.dto.DireccionResponse;
import com.origincrow.authservice.dto.EliminarCuentaRequest;
import com.origincrow.authservice.dto.PerfilRequest;
import com.origincrow.authservice.dto.PerfilResponse;
import com.origincrow.authservice.entity.AppUser;
import com.origincrow.authservice.service.JwtService;
import com.origincrow.authservice.service.PerfilService;
import com.origincrow.authservice.service.SeguridadService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** "Mi cuenta": cada persona solo ve y cambia lo suyo (el correo sale del token, nunca del cuerpo). */
@RestController
@RequestMapping("/api/auth/perfil")
@RequiredArgsConstructor
public class PerfilController {

    private final PerfilService perfil;
    private final SeguridadService seguridad;
    private final JwtService jwt;

    private static String rol(Authentication a) {
        return a.getAuthorities().stream().findFirst()
                .map(x -> x.getAuthority().replace("ROLE_", "")).orElse("CLIENTE");
    }

    @GetMapping
    public PerfilResponse ver(Authentication a) {
        return perfil.perfil(a.getName(), rol(a));
    }

    @PutMapping
    public PerfilResponse actualizar(@Valid @RequestBody PerfilRequest r, Authentication a, HttpServletRequest http) {
        PerfilResponse p = perfil.actualizar(a.getName(), rol(a), r);
        seguridad.registrar("PERFIL_ACTUALIZADO", a.getName(), http, null);
        return p;
    }

    @GetMapping("/direcciones")
    public List<DireccionResponse> direcciones(Authentication a) {
        return perfil.direcciones(a.getName());
    }

    @PostMapping("/direcciones")
    public ResponseEntity<DireccionResponse> crear(@Valid @RequestBody DireccionRequest r, Authentication a) {
        return ResponseEntity.status(HttpStatus.CREATED).body(perfil.crearDireccion(a.getName(), r));
    }

    @PutMapping("/direcciones/{id}")
    public DireccionResponse editar(@PathVariable Long id, @Valid @RequestBody DireccionRequest r, Authentication a) {
        return perfil.editarDireccion(a.getName(), id, r);
    }

    @PostMapping("/direcciones/{id}/predeterminada")
    public DireccionResponse predeterminar(@PathVariable Long id, Authentication a) {
        return perfil.predeterminar(a.getName(), id);
    }

    @DeleteMapping("/direcciones/{id}")
    public ResponseEntity<Void> borrar(@PathVariable Long id, Authentication a) {
        perfil.borrarDireccion(a.getName(), id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/actividad")
    public List<ActividadResponse> actividad(Authentication a) {
        return perfil.actividad(a.getName(), 20);
    }

    /** Cierra la sesión en todos los dispositivos; este sigue con un token nuevo. */
    @PostMapping("/sesiones/cerrar")
    public AuthResponse cerrarSesiones(Authentication a, HttpServletRequest http) {
        String rol = rol(a);
        AppUser u = perfil.cerrarSesiones(a.getName());
        seguridad.registrar("SESIONES_CERRADAS", u.getCorreo(), http, "por el titular");
        return new AuthResponse(jwt.generateToken(u, rol), u.getId(), u.getNombre(), u.getCorreo(), rol);
    }

    /** Copia de los datos personales (derecho de acceso). */
    @GetMapping("/datos")
    public ResponseEntity<Map<String, Object>> datos(Authentication a, HttpServletRequest http) {
        Map<String, Object> d = perfil.exportar(a.getName(), rol(a));
        seguridad.registrar("DATOS_DESCARGADOS", a.getName(), http, null);
        return ResponseEntity.ok()
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(d);
    }

    /** Elimina la cuenta (derecho de supresión). */
    @PostMapping("/eliminar")
    public Map<String, Object> eliminar(@Valid @RequestBody EliminarCuentaRequest r, Authentication a, HttpServletRequest http) {
        String quedo = perfil.eliminar(a.getName(), rol(a), r);
        String motivo = r.getMotivo() == null || r.getMotivo().isBlank() ? null : "motivo: " + r.getMotivo().trim();
        seguridad.registrar("CUENTA_ELIMINADA", quedo, http, motivo);
        return Map.of("mensaje", "Eliminamos tu cuenta y tus datos personales. Gracias por haber sido parte de Origin Crow.");
    }
}
