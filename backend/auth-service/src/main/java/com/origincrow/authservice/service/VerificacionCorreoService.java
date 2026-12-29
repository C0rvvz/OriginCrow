package com.origincrow.authservice.service;

import com.origincrow.authservice.entity.AppUser;
import com.origincrow.authservice.entity.EmailVerificationToken;
import com.origincrow.authservice.exception.BusinessException;
import com.origincrow.authservice.exception.EmailAlreadyExistsException;
import com.origincrow.authservice.exception.InvalidCredentialsException;
import com.origincrow.authservice.repository.AppUserRepository;
import com.origincrow.authservice.repository.EmailVerificationTokenRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.HtmlUtils;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.Locale;

/** Confirmar el correo de las cuentas nuevas con un enlace de un solo uso. */
@Service
public class VerificacionCorreoService {

    static final int HORAS_VIGENCIA = 24;
    static final int MAXIMO_POR_HORA = 3;
    static final int SEGUNDOS_ENTRE_ENVIOS = 60;

    private final AppUserRepository usuarios;
    private final EmailVerificationTokenRepository tokens;
    private final CorreoService correo;
    private final String urlPublica;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    private final SecureRandom azar = new SecureRandom();

    public VerificacionCorreoService(AppUserRepository usuarios, EmailVerificationTokenRepository tokens, CorreoService correo,
                                     @Value("${app.public-base-url:http://localhost:5173}") String urlPublica) {
        this.usuarios = usuarios;
        this.tokens = tokens;
        this.correo = correo;
        this.urlPublica = urlPublica.replaceAll("/+$", "");
    }

    public static boolean verificado(AppUser user) {
        return !Boolean.FALSE.equals(user.getCorreoVerificado());
    }

    /** Envía el enlace a una cuenta recién creada. */
    @Transactional
    public void enviar(AppUser user) {
        LocalDateTime ahora = LocalDateTime.now();
        // un enlace nuevo anula los anteriores
        tokens.findByUser_IdAndUsadoIsNull(user.getId()).forEach(t -> t.setUsado(ahora));
        byte[] b = new byte[32];
        azar.nextBytes(b);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(b);
        EmailVerificationToken t = new EmailVerificationToken();
        t.setUser(user);
        t.setTokenHash(PasswordService.hash(token));
        t.setCreado(ahora);
        t.setExpira(ahora.plusHours(HORAS_VIGENCIA));
        tokens.save(t);

        String enlace = urlPublica + "/verificar-correo?token=" + token;
        String nombre = user.getNombre() == null ? "" : user.getNombre().split(" ")[0];
        String hola = nombre.isBlank() ? "Hola" : "Hola, " + HtmlUtils.htmlEscape(nombre);
        String html = """
                <div style="font-family:Arial,Helvetica,sans-serif;max-width:480px;margin:auto;color:#141216">
                  <p style="font-size:20px;font-weight:800;font-style:italic;letter-spacing:.02em">ORIGIN CROW</p>
                  <p>%s:</p>
                  <p>Gracias por crear tu cuenta. Para activarla, confirma que este es tu correo. El enlace sirve una sola vez durante %d horas.</p>
                  <p style="margin:28px 0"><a href="%s" style="background:#0b0a0c;color:#fff;text-decoration:none;font-weight:700;padding:14px 26px;border-radius:999px;display:inline-block">Confirmar mi correo</a></p>
                  <p style="font-size:13px;color:#77706a">Si no creaste una cuenta en Origin Crow, ignora este correo.</p>
                </div>""".formatted(hola, HORAS_VIGENCIA, enlace);
        String texto = "%s:\n\nGracias por crear tu cuenta en Origin Crow. Para activarla, abre este enlace (sirve una vez durante %d horas):\n%s\n\nSi no creaste una cuenta, ignora este correo."
                .formatted(nombre.isBlank() ? "Hola" : "Hola, " + nombre, HORAS_VIGENCIA, enlace);
        correo.enviar(user.getCorreo(), user.getNombre(), "Confirma tu correo · Origin Crow", html, texto);
    }

    /**
     * Vuelve a mandar el enlace. Responde igual exista o no la cuenta, para no revelar qué correos están registrados.
     * Máximo 3 por hora y uno por minuto.
     */
    @Transactional
    public void reenviar(String correoCrudo) {
        AppUser user = usuarios.findByCorreo(normalizar(correoCrudo)).orElse(null);
        if (user == null || verificado(user) || "INACTIVO".equalsIgnoreCase(user.getEstado())) return;
        if (!puedeEnviar(user)) return;
        enviar(user);
    }

    /** Confirma el correo y devuelve la cuenta para iniciar la sesión. */
    @Transactional
    public AppUser verificar(String token) {
        EmailVerificationToken t = tokens.findByTokenHash(PasswordService.hash(token))
                .orElseThrow(() -> new BusinessException("El enlace no es válido. Pide uno nuevo."));
        LocalDateTime ahora = LocalDateTime.now();
        AppUser user = t.getUser();
        if (t.getUsado() != null) {
            throw new BusinessException(verificado(user) ? "Tu correo ya está confirmado. Inicia sesión." : "Este enlace ya no sirve. Pide uno nuevo.");
        }
        if (t.getExpira().isBefore(ahora)) throw new BusinessException("El enlace venció. Pide uno nuevo.");
        if ("INACTIVO".equalsIgnoreCase(user.getEstado())) throw new BusinessException("La cuenta está inactiva.");
        t.setUsado(ahora);
        user.setCorreoVerificado(true);
        return usuarios.save(user);
    }

    /** Corrige el correo de una cuenta que aún no lo confirma y manda el enlace a la dirección nueva. */
    @Transactional
    public String cambiarCorreo(String correoActual, String password, String correoNuevo) {
        AppUser user = usuarios.findByCorreo(normalizar(correoActual))
                .orElseThrow(() -> new InvalidCredentialsException("El correo o la contraseña no coinciden."));
        if (!encoder.matches(password, user.getPasswordHash())) throw new InvalidCredentialsException("El correo o la contraseña no coinciden.");
        if (verificado(user)) throw new BusinessException("Esta cuenta ya confirmó su correo. Puedes cambiarlo desde tu cuenta.");
        String nuevo = normalizar(correoNuevo);
        if (nuevo.equals(user.getCorreo())) throw new BusinessException("Ese ya es el correo de tu cuenta.");
        if (usuarios.existsByCorreo(nuevo)) throw new EmailAlreadyExistsException("Ese correo ya tiene una cuenta.");
        // a una dirección nueva sí se puede mandar enseguida; solo cuenta el límite por hora
        if (tokens.countByUser_IdAndCreadoAfter(user.getId(), LocalDateTime.now().minusHours(1)) >= MAXIMO_POR_HORA) {
            throw new BusinessException("Pediste varios enlaces seguidos. Intenta de nuevo en una hora.");
        }
        user.setCorreo(nuevo);
        usuarios.save(user);
        enviar(user);
        return nuevo;
    }

    private boolean puedeEnviar(AppUser user) {
        LocalDateTime ahora = LocalDateTime.now();
        if (tokens.countByUser_IdAndCreadoAfter(user.getId(), ahora.minusHours(1)) >= MAXIMO_POR_HORA) return false;
        return tokens.findFirstByUser_IdOrderByCreadoDesc(user.getId())
                .map(t -> t.getCreado().isBefore(ahora.minusSeconds(SEGUNDOS_ENTRE_ENVIOS)))
                .orElse(true);
    }

    private static String normalizar(String c) {
        return c == null ? "" : c.trim().toLowerCase(Locale.ROOT);
    }
}
