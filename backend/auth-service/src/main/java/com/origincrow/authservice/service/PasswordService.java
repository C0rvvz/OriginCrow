package com.origincrow.authservice.service;

import com.origincrow.authservice.entity.AppUser;
import com.origincrow.authservice.entity.PasswordResetToken;
import com.origincrow.authservice.exception.BusinessException;
import com.origincrow.authservice.exception.InvalidCredentialsException;
import com.origincrow.authservice.repository.AppUserRepository;
import com.origincrow.authservice.repository.PasswordResetTokenRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.HtmlUtils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;

/** Recuperar y cambiar la contraseña. */
@Service
public class PasswordService {

    static final int MINUTOS_VIGENCIA = 30;
    static final int MAXIMO_POR_HORA = 3;

    private final AppUserRepository usuarios;
    private final PasswordResetTokenRepository tokens;
    private final CorreoService correo;
    private final String urlPublica;
    /** Tiempo mínimo de respuesta al pedir el enlace: exista o no la cuenta, se tarda lo mismo. */
    private final long minimoRespuestaMs;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    private final SecureRandom azar = new SecureRandom();

    public PasswordService(AppUserRepository usuarios, PasswordResetTokenRepository tokens, CorreoService correo,
                           String urlPublica) {
        this(usuarios, tokens, correo, urlPublica, 0);
    }

    @Autowired
    public PasswordService(AppUserRepository usuarios, PasswordResetTokenRepository tokens, CorreoService correo,
                           @Value("${app.public-base-url:http://localhost:5173}") String urlPublica,
                           @Value("${app.password.forgot.min-ms:1200}") long minimoRespuestaMs) {
        this.usuarios = usuarios;
        this.tokens = tokens;
        this.correo = correo;
        this.urlPublica = urlPublica.replaceAll("/+$", "");
        this.minimoRespuestaMs = Math.max(0, minimoRespuestaMs);
    }

    /**
     * Completa el tiempo mínimo de respuesta desde {@code inicioNanos}. Así quien prueba correos
     * no puede saber por la demora (enviar un correo tarda más) cuáles tienen cuenta.
     */
    public void igualarTiempo(long inicioNanos) {
        long resta = minimoRespuestaMs - (System.nanoTime() - inicioNanos) / 1_000_000;
        if (resta <= 0) return;
        try {
            Thread.sleep(resta);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /**
     * Manda el enlace si el correo tiene cuenta activa. Responde igual exista o no la cuenta,
     * para no revelar qué correos están registrados.
     */
    @Transactional
    public void solicitar(String correoCrudo) {
        String correoUsuario = correoCrudo.trim().toLowerCase(Locale.ROOT);
        AppUser user = usuarios.findByCorreo(correoUsuario).orElse(null);
        if (user == null || "INACTIVO".equalsIgnoreCase(user.getEstado())) return;
        LocalDateTime ahora = LocalDateTime.now();
        if (tokens.countByUser_IdAndCreadoAfter(user.getId(), ahora.minusHours(1)) >= MAXIMO_POR_HORA) return;

        // un enlace nuevo anula los anteriores
        tokens.findByUser_IdAndUsadoIsNull(user.getId()).forEach(t -> t.setUsado(ahora));

        byte[] b = new byte[32];
        azar.nextBytes(b);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(b);
        PasswordResetToken t = new PasswordResetToken();
        t.setUser(user);
        t.setTokenHash(hash(token));
        t.setCreado(ahora);
        t.setExpira(ahora.plusMinutes(MINUTOS_VIGENCIA));
        tokens.save(t);

        String enlace = urlPublica + "/recuperar?token=" + token;
        String nombre = user.getNombre() == null ? "" : user.getNombre().split(" ")[0];
        String hola = nombre.isBlank() ? "Hola" : "Hola, " + HtmlUtils.htmlEscape(nombre);
        String html = """
                <div style="font-family:Arial,Helvetica,sans-serif;max-width:480px;margin:auto;color:#141216">
                  <p style="font-size:20px;font-weight:800;font-style:italic;letter-spacing:.02em">ORIGIN CROW</p>
                  <p>%s:</p>
                  <p>Pediste crear una contraseña nueva para tu cuenta. Toca el botón; el enlace sirve una sola vez durante %d minutos.</p>
                  <p style="margin:28px 0"><a href="%s" style="background:#0b0a0c;color:#fff;text-decoration:none;font-weight:700;padding:14px 26px;border-radius:999px;display:inline-block">Crear contraseña nueva</a></p>
                  <p style="font-size:13px;color:#77706a">Si no fuiste tú, ignora este correo: tu contraseña sigue igual.</p>
                </div>""".formatted(hola, MINUTOS_VIGENCIA, enlace);
        String texto = "%s:\n\nPediste crear una contraseña nueva para tu cuenta de Origin Crow.\nAbre este enlace (sirve una vez durante %d minutos):\n%s\n\nSi no fuiste tú, ignora este correo."
                .formatted(nombre.isBlank() ? "Hola" : "Hola, " + nombre, MINUTOS_VIGENCIA, enlace);
        correo.enviar(user.getCorreo(), user.getNombre(), "Crea tu contraseña nueva · Origin Crow", html, texto);
    }

    /** Devuelve el correo de la cuenta, para el registro de seguridad. */
    @Transactional
    public String restablecer(String token, String nueva) {
        PasswordResetToken t = tokens.findByTokenHash(hash(token))
                .orElseThrow(() -> new BusinessException("El enlace no es válido. Pide uno nuevo."));
        LocalDateTime ahora = LocalDateTime.now();
        if (t.getUsado() != null) throw new BusinessException("Este enlace ya se usó. Pide uno nuevo.");
        if (t.getExpira().isBefore(ahora)) throw new BusinessException("El enlace venció. Pide uno nuevo.");
        AppUser user = t.getUser();
        if ("INACTIVO".equalsIgnoreCase(user.getEstado())) throw new BusinessException("La cuenta está inactiva.");
        guardar(user, nueva, ahora);
        t.setUsado(ahora);
        return user.getCorreo();
    }

    /** Devuelve el usuario para que el controlador le dé un token nuevo: los anteriores dejan de servir. */
    @Transactional
    public AppUser cambiar(String correoUsuario, String actual, String nueva) {
        AppUser user = usuarios.findByCorreo(correoUsuario)
                .orElseThrow(() -> new InvalidCredentialsException("Tu sesión no es válida"));
        if (!encoder.matches(actual, user.getPasswordHash())) throw new BusinessException("La contraseña actual no coincide.");
        if (actual.equals(nueva)) throw new BusinessException("La contraseña nueva debe ser distinta de la actual.");
        guardar(user, nueva, LocalDateTime.now());
        return user;
    }

    private void guardar(AppUser user, String nueva, LocalDateTime ahora) {
        if (nueva == null || nueva.length() < 8 || nueva.length() > 72) {
            throw new BusinessException("La contraseña debe tener entre 8 y 72 caracteres.");
        }
        user.setPasswordHash(encoder.encode(nueva));
        user.setPasswordCambiada(ahora);
        user.setClaveLocal(null); // ya conoce su contraseña (también si entraba con Google o Facebook)
        user.setSesionesDesde(ahora);
        usuarios.save(user);
    }

    static String hash(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
