package com.origincrow.authservice.service;

import com.origincrow.authservice.client.VentasClient;
import com.origincrow.authservice.dto.ActividadResponse;
import com.origincrow.authservice.dto.DireccionRequest;
import com.origincrow.authservice.dto.DireccionResponse;
import com.origincrow.authservice.dto.EliminarCuentaRequest;
import com.origincrow.authservice.dto.PerfilRequest;
import com.origincrow.authservice.dto.PerfilResponse;
import com.origincrow.authservice.entity.AppUser;
import com.origincrow.authservice.entity.Direccion;
import com.origincrow.authservice.exception.BusinessException;
import com.origincrow.authservice.exception.InvalidCredentialsException;
import com.origincrow.authservice.exception.ResourceNotFoundException;
import com.origincrow.authservice.exception.TooManyAttemptsException;
import com.origincrow.authservice.repository.AppUserRepository;
import com.origincrow.authservice.repository.DireccionRepository;
import com.origincrow.authservice.repository.EmailVerificationTokenRepository;
import com.origincrow.authservice.repository.PasswordResetTokenRepository;
import com.origincrow.authservice.repository.SecurityEventRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Perfil del cliente: sus datos, direcciones, preferencias, sesiones, copia de sus datos y
 * eliminación de la cuenta (derechos de acceso, rectificación y supresión de la Ley 1581 de 2012).
 */
@Service
public class PerfilService {

    public static final int MAX_DIRECCIONES = 5;
    static final String CUENTA_ELIMINADA = "Cuenta eliminada";
    private static final String CLIENTE = "CLIENTE";

    private final AppUserRepository usuarios;
    private final DireccionRepository direcciones;
    private final SecurityEventRepository eventos;
    private final PasswordResetTokenRepository tokensClave;
    private final EmailVerificationTokenRepository tokensCorreo;
    private final SeguridadService seguridad;
    private final VentasClient ventas;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    private final SecureRandom azar = new SecureRandom();

    public PerfilService(AppUserRepository usuarios, DireccionRepository direcciones, SecurityEventRepository eventos,
                         PasswordResetTokenRepository tokensClave, EmailVerificationTokenRepository tokensCorreo,
                         SeguridadService seguridad, VentasClient ventas) {
        this.usuarios = usuarios;
        this.direcciones = direcciones;
        this.eventos = eventos;
        this.tokensClave = tokensClave;
        this.tokensCorreo = tokensCorreo;
        this.seguridad = seguridad;
        this.ventas = ventas;
    }

    // ---------------------------------------------------------------- datos

    public AppUser usuario(String correo) {
        return usuarios.findByCorreo(correo)
                .filter(u -> u.getEliminada() == null)
                .orElseThrow(() -> new InvalidCredentialsException("Tu sesión no es válida"));
    }

    public PerfilResponse perfil(String correo, String rol) {
        return respuesta(usuario(correo), rol);
    }

    @Transactional
    public PerfilResponse actualizar(String correo, String rol, PerfilRequest r) {
        AppUser u = usuario(correo);
        String tipo = vacioANull(r.getTipoDocumento());
        String numero = vacioANull(r.getNumeroDocumento());
        if ((tipo == null) != (numero == null)) {
            throw new BusinessException("Para guardar el documento elige el tipo y escribe el número.");
        }
        if (r.getFechaNacimiento() != null && r.getFechaNacimiento().isBefore(LocalDate.now().minusYears(110))) {
            throw new BusinessException("Revisa la fecha de nacimiento.");
        }
        u.setNombre(r.getNombre().trim().replaceAll("\\s+", " "));
        u.setTelefono(vacioANull(r.getTelefono()));
        u.setFechaNacimiento(r.getFechaNacimiento());
        u.setTipoDocumento(tipo);
        u.setNumeroDocumento(numero == null ? null : numero.toUpperCase(Locale.ROOT));
        u.setTallaSuperior(vacioANull(r.getTallaSuperior()));
        u.setTallaInferior(vacioANull(r.getTallaInferior()));
        u.setTallaGorra(vacioANull(r.getTallaGorra()));
        u.setAjusteGorra(vacioANull(r.getAjusteGorra()));
        u.setNovedadesCorreo(Boolean.TRUE.equals(r.getNovedadesCorreo()));
        u.setNovedadesWhatsapp(Boolean.TRUE.equals(r.getNovedadesWhatsapp()));
        return respuesta(usuarios.save(u), rol);
    }

    // ---------------------------------------------------------------- direcciones

    public List<DireccionResponse> direcciones(String correo) {
        return direcciones.findByUser_IdOrderByPredeterminadaDescCreadaAsc(usuario(correo).getId())
                .stream().map(DireccionResponse::de).toList();
    }

    @Transactional
    public DireccionResponse crearDireccion(String correo, DireccionRequest r) {
        AppUser u = usuario(correo);
        long cuantas = direcciones.countByUser_Id(u.getId());
        if (cuantas >= MAX_DIRECCIONES) {
            throw new BusinessException("Puedes guardar hasta " + MAX_DIRECCIONES + " direcciones. Borra una para agregar otra.");
        }
        Direccion d = new Direccion();
        d.setUser(u);
        d.setCreada(LocalDateTime.now());
        copiar(r, d);
        boolean principal = r.isPredeterminada() || cuantas == 0;
        if (principal) quitarPredeterminada(u.getId());
        d.setPredeterminada(principal);
        return DireccionResponse.de(direcciones.save(d));
    }

    @Transactional
    public DireccionResponse editarDireccion(String correo, Long id, DireccionRequest r) {
        AppUser u = usuario(correo);
        Direccion d = propia(u, id);
        copiar(r, d);
        if (r.isPredeterminada() && !d.isPredeterminada()) {
            quitarPredeterminada(u.getId());
            d.setPredeterminada(true);
        }
        return DireccionResponse.de(direcciones.save(d));
    }

    @Transactional
    public void borrarDireccion(String correo, Long id) {
        AppUser u = usuario(correo);
        Direccion d = propia(u, id);
        boolean eraPrincipal = d.isPredeterminada();
        direcciones.delete(d);
        direcciones.flush();
        if (eraPrincipal) {
            direcciones.findByUser_IdOrderByPredeterminadaDescCreadaAsc(u.getId()).stream().findFirst().ifPresent(otra -> {
                otra.setPredeterminada(true);
                direcciones.save(otra);
            });
        }
    }

    @Transactional
    public DireccionResponse predeterminar(String correo, Long id) {
        AppUser u = usuario(correo);
        Direccion d = propia(u, id);
        quitarPredeterminada(u.getId());
        d.setPredeterminada(true);
        return DireccionResponse.de(direcciones.save(d));
    }

    private Direccion propia(AppUser u, Long id) {
        // si la dirección es de otra persona responde igual que si no existiera
        return direcciones.findByIdAndUser_Id(id, u.getId())
                .orElseThrow(() -> new ResourceNotFoundException("No encontramos esa dirección"));
    }

    private void quitarPredeterminada(Long userId) {
        for (Direccion otra : direcciones.findByUser_IdOrderByPredeterminadaDescCreadaAsc(userId)) {
            if (otra.isPredeterminada()) {
                otra.setPredeterminada(false);
                direcciones.save(otra);
            }
        }
        direcciones.flush();
    }

    private static void copiar(DireccionRequest r, Direccion d) {
        d.setAlias(r.getAlias().trim());
        d.setDestinatario(r.getDestinatario().trim());
        d.setTelefono(r.getTelefono().trim());
        d.setDepartamento(r.getDepartamento().trim());
        d.setCiudad(r.getCiudad().trim());
        d.setDireccion(r.getDireccion().trim());
        d.setDetalle(vacioANull(r.getDetalle()));
        d.setBarrio(vacioANull(r.getBarrio()));
        d.setIndicaciones(vacioANull(r.getIndicaciones()));
    }

    // ---------------------------------------------------------------- seguridad

    public List<ActividadResponse> actividad(String correo, int cantidad) {
        AppUser u = usuario(correo);
        return eventos.findByCorreoOrderByFechaDesc(u.getCorreo(), PageRequest.of(0, Math.max(1, Math.min(cantidad, 100))))
                .stream().map(e -> new ActividadResponse(e.getFecha(), e.getTipo(), ocultarIp(e.getIp()), e.getNavegador()))
                .toList();
    }

    /** Todos los tokens emitidos antes de ahora dejan de servir (en todos los dispositivos). */
    @Transactional
    public AppUser cerrarSesiones(String correo) {
        AppUser u = usuario(correo);
        u.setSesionesDesde(LocalDateTime.now());
        return usuarios.save(u);
    }

    // ---------------------------------------------------------------- portabilidad

    /** Eventos de seguridad que van en la descarga: los más recientes, para que el PDF siga siendo legible. */
    public static final int ACTIVIDAD_EN_DESCARGA = 50;

    /** Copia de los datos que guarda auth-service (pedidos, prendas y escaneos los suma la tienda). */
    public Map<String, Object> exportar(String correo, String rol) {
        AppUser u = usuario(correo);
        Map<String, Object> datos = new LinkedHashMap<>();
        datos.put("generado", LocalDateTime.now());
        datos.put("responsable", "Origin Crow");
        datos.put("perfil", respuesta(u, rol));
        datos.put("direcciones", direcciones(correo));
        datos.put("actividadDeSeguridad", actividad(correo, ACTIVIDAD_EN_DESCARGA));
        return datos;
    }

    // ---------------------------------------------------------------- supresión

    /**
     * Elimina la cuenta del cliente. Borra sus datos personales y direcciones, cierra todas sus sesiones y
     * le pide a sales-service quitar sus datos de contacto de los pedidos. Montos, prendas y fechas de los
     * pedidos se conservan sin datos personales como soporte contable.
     *
     * @return correo con el que quedó la cuenta (anonimizado)
     */
    @Transactional
    public String eliminar(String correo, String rol, EliminarCuentaRequest r) {
        if (!CLIENTE.equals(rol)) {
            throw new BusinessException("Las cuentas del equipo las elimina un administrador desde el panel.");
        }
        AppUser u = usuario(correo);
        if (!"ELIMINAR".equalsIgnoreCase(r.getPalabra().trim())) {
            throw new BusinessException("Escribe ELIMINAR para confirmar.");
        }
        long espera = seguridad.minutosBloqueo(u.getCorreo());
        if (espera > 0) {
            throw new TooManyAttemptsException("Hiciste varios intentos seguidos. Intenta de nuevo en " + espera + " min.");
        }
        boolean conClave = !Boolean.FALSE.equals(u.getClaveLocal());
        boolean confirmado = conClave
                ? encoder.matches(r.getConfirmacion(), u.getPasswordHash())
                : r.getConfirmacion().trim().equalsIgnoreCase(u.getCorreo());
        if (!confirmado) {
            seguridad.fallo(u.getCorreo());
            throw new BusinessException(conClave ? "La contraseña no es correcta." : "Escribe el correo de tu cuenta tal como aparece arriba.");
        }
        seguridad.exito(u.getCorreo());

        // primero los pedidos: si sales-service no responde o hay pedidos en camino, la cuenta no se toca
        ventas.anonimizarCliente(u.getId());

        LocalDateTime ahora = LocalDateTime.now();
        direcciones.deleteByUser_Id(u.getId());
        tokensClave.deleteByUser_Id(u.getId());
        tokensCorreo.deleteByUser_Id(u.getId());

        String nuevoCorreo = "eliminada-" + u.getId() + "@cuentas.origincrow.invalid";
        byte[] b = new byte[32];
        azar.nextBytes(b);
        u.setCorreo(nuevoCorreo);
        u.setNombre(CUENTA_ELIMINADA);
        u.setPasswordHash(encoder.encode(Base64.getEncoder().encodeToString(b)));
        u.setTelefono(null);
        u.setFechaNacimiento(null);
        u.setTipoDocumento(null);
        u.setNumeroDocumento(null);
        u.setUbicacion(null);
        u.setFotoPerfil(null);
        u.setTallaSuperior(null);
        u.setTallaInferior(null);
        u.setTallaGorra(null);
        u.setAjusteGorra(null);
        u.setNovedadesCorreo(false);
        u.setNovedadesWhatsapp(false);
        u.setClaveLocal(false);
        u.setEstado("INACTIVO");
        u.setEliminada(ahora);
        u.setSesionesDesde(ahora);
        usuarios.save(u);
        return nuevoCorreo;
    }

    // ---------------------------------------------------------------- ayudas

    private PerfilResponse respuesta(AppUser u, String rol) {
        return new PerfilResponse(u.getId(), u.getNombre(), u.getCorreo(), rol, u.getTelefono(), u.getFechaNacimiento(),
                u.getTipoDocumento(), u.getNumeroDocumento(), u.getTallaSuperior(), u.getTallaInferior(), u.getTallaGorra(), u.getAjusteGorra(),
                Boolean.TRUE.equals(u.getNovedadesCorreo()), Boolean.TRUE.equals(u.getNovedadesWhatsapp()),
                u.getFotoPerfil(), u.getFechaRegistro(), !Boolean.FALSE.equals(u.getClaveLocal()));
    }

    private static String vacioANull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    /** 181.52.10.7 -> 181.52.*.* ; IPv6 -> primeros dos bloques. */
    static String ocultarIp(String ip) {
        if (ip == null || ip.isBlank()) return null;
        if (ip.contains(".")) {
            String[] p = ip.split("\\.");
            return p.length == 4 ? p[0] + "." + p[1] + ".*.*" : "*";
        }
        String[] p = ip.split(":");
        return p.length > 2 ? p[0] + ":" + p[1] + ":*" : "*";
    }
}
