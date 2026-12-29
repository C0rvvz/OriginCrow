package com.origincrow.authservice.controller;

import com.origincrow.authservice.dto.AuthResponse;
import com.origincrow.authservice.dto.LoginRequest;
import com.origincrow.authservice.dto.RegisterRequest;
import com.origincrow.authservice.dto.SocialLoginRequest;
import com.origincrow.authservice.dto.OlvideRequest;
import com.origincrow.authservice.dto.RestablecerRequest;
import com.origincrow.authservice.dto.CambiarPasswordRequest;
import com.origincrow.authservice.service.PasswordService;
import com.origincrow.authservice.service.SeguridadService;
import com.origincrow.authservice.service.CaptchaService;
import com.origincrow.authservice.service.VerificacionCorreoService;
import com.origincrow.authservice.dto.ReenviarVerificacionRequest;
import com.origincrow.authservice.dto.VerificarCorreoRequest;
import com.origincrow.authservice.dto.CambiarCorreoRequest;
import com.origincrow.authservice.entity.AppUser;
import com.origincrow.authservice.exception.InvalidCredentialsException;
import com.origincrow.authservice.exception.TooManyAttemptsException;
import jakarta.servlet.http.HttpServletRequest;
import com.origincrow.authservice.service.SocialAuthService;
import com.origincrow.authservice.service.JwtService;
import com.origincrow.authservice.service.interfaces.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.Authentication;
import com.origincrow.authservice.dto.MeResponse;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.PostMapping;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private static final String KEY_MENSAJE = "mensaje";
    private static final String KEY_ESTADO = "estado";
    private static final String KEY_VALID = "valid";
    private static final String BEARER_PREFIX = "Bearer ";
    private static final String MENSAJE_TOKEN_REQUERIDO = "Token de autorización requerido";
    private static final String MENSAJE_TOKEN_INVALIDO = "Token inválido, expirado o revocado";
    private static final int ESTADO_OK = 200;
    private static final int ESTADO_UNAUTHORIZED = 401;

    private final AuthService authService;
    private final JwtService jwtService;
    private final SocialAuthService socialAuthService;
    private final PasswordService passwordService;
    private final SeguridadService seguridad;
    private final CaptchaService captcha;
    private final VerificacionCorreoService verificacion;

    @PostMapping("/register")
    public ResponseEntity<Map<String, Object>> register(@Valid @RequestBody RegisterRequest request, HttpServletRequest http) {
        captcha.validar(request.getCaptcha(), SeguridadService.ipDe(http));
        AppUser user = authService.register(request);
        verificacion.enviar(user);
        seguridad.registrar("REGISTRO", user.getCorreo(), http, null);
        Map<String, Object> cuerpo = new LinkedHashMap<>();
        cuerpo.put(KEY_MENSAJE, "Te enviamos un enlace para confirmar tu correo.");
        cuerpo.put("correo", user.getCorreo());
        cuerpo.put("verificacion", "PENDIENTE");
        return ResponseEntity.status(HttpStatus.CREATED).body(cuerpo);
    }

    /** Abre el enlace del correo: confirma la cuenta e inicia la sesión. */
    @PostMapping("/email/verify")
    public ResponseEntity<AuthResponse> verificarCorreo(@Valid @RequestBody VerificarCorreoRequest request, HttpServletRequest http) {
        AppUser user = verificacion.verificar(request.getToken());
        seguridad.registrar("CORREO_VERIFICADO", user.getCorreo(), http, null);
        return ResponseEntity.ok(new AuthResponse(jwtService.generateToken(user, "CLIENTE"), user.getId(), user.getNombre(), user.getCorreo(), "CLIENTE"));
    }

    /** Siempre responde lo mismo, exista o no la cuenta. */
    @PostMapping("/email/resend")
    public ResponseEntity<Map<String, Object>> reenviarVerificacion(@Valid @RequestBody ReenviarVerificacionRequest request, HttpServletRequest http) {
        captcha.validar(request.getCaptcha(), SeguridadService.ipDe(http));
        verificacion.reenviar(request.getCorreo());
        seguridad.registrar("VERIFICACION_REENVIADA", request.getCorreo(), http, null);
        return ResponseEntity.ok(Map.of(KEY_MENSAJE, "Si la cuenta está pendiente, te enviamos un enlace nuevo. Revisa también la carpeta de spam.", KEY_ESTADO, ESTADO_OK));
    }

    @PostMapping("/email/change")
    public ResponseEntity<Map<String, Object>> cambiarCorreo(@Valid @RequestBody CambiarCorreoRequest request, HttpServletRequest http) {
        captcha.validar(request.getCaptcha(), SeguridadService.ipDe(http));
        String nuevo = verificacion.cambiarCorreo(request.getCorreo(), request.getPassword(), request.getCorreoNuevo());
        seguridad.registrar("CORREO_CAMBIADO", nuevo, http, "Antes: " + request.getCorreo());
        return ResponseEntity.ok(Map.of(KEY_MENSAJE, "Listo. Te enviamos el enlace a tu correo nuevo.", "correo", nuevo, KEY_ESTADO, ESTADO_OK));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request, HttpServletRequest http) {
        captcha.validar(request.getCaptcha(), SeguridadService.ipDe(http));
        long espera = seguridad.minutosBloqueo(request.getCorreo());
        if (espera > 0) {
            seguridad.registrar("LOGIN_BLOQUEADO", request.getCorreo(), http, "Intento durante el bloqueo");
            throw new TooManyAttemptsException(mensajeBloqueo(espera));
        }
        AuthResponse response;
        try {
            response = authService.login(request);
        } catch (InvalidCredentialsException e) {
            boolean bloqueo = seguridad.fallo(request.getCorreo());
            seguridad.registrar(bloqueo ? "BLOQUEO" : "LOGIN_FALLIDO", request.getCorreo(), http, bloqueo ? "5 intentos fallidos: bloqueada 15 min" : null);
            if (bloqueo) throw new TooManyAttemptsException(mensajeBloqueo(SeguridadService.BLOQUEO.toMinutes()), e);
            throw e;
        }
        seguridad.exito(request.getCorreo());
        seguridad.sesionUnica(response.getCorreo(), response.getRol(), jwtService.extractIssuedAt(response.getToken()));
        seguridad.registrar("LOGIN", response.getCorreo(), http, response.getRol());
        return ResponseEntity.ok(response);
    }

    /** Ids públicos de Google y Facebook para pintar los botones (null si no están configurados). */
    @GetMapping("/social/config")
    public ResponseEntity<Map<String, Object>> socialConfig() {
        Map<String, Object> c = new LinkedHashMap<>(socialAuthService.configuracion());
        c.put("captcha", captcha.siteKeyPublica());
        return ResponseEntity.ok(c);
    }

    @PostMapping("/social/google")
    public ResponseEntity<AuthResponse> google(@Valid @RequestBody SocialLoginRequest request, HttpServletRequest http) {
        AuthResponse r = socialAuthService.conGoogle(request.getToken());
        seguridad.registrar("LOGIN_GOOGLE", r.getCorreo(), http, null);
        return ResponseEntity.ok(r);
    }

    @PostMapping("/social/facebook")
    public ResponseEntity<AuthResponse> facebook(@Valid @RequestBody SocialLoginRequest request, HttpServletRequest http) {
        AuthResponse r = socialAuthService.conFacebook(request.getToken());
        seguridad.registrar("LOGIN_FACEBOOK", r.getCorreo(), http, null);
        return ResponseEntity.ok(r);
    }

    /** Siempre responde lo mismo, exista o no la cuenta. */
    @PostMapping("/password/forgot")
    public ResponseEntity<Map<String, Object>> olvide(@Valid @RequestBody OlvideRequest request, HttpServletRequest http) {
        captcha.validar(request.getCaptcha(), SeguridadService.ipDe(http));
        long inicio = System.nanoTime();
        try {
            passwordService.solicitar(request.getCorreo());
        } finally {
            passwordService.igualarTiempo(inicio);
        }
        seguridad.registrar("RECUPERAR_PEDIDO", request.getCorreo(), http, null);
        return ResponseEntity.ok(Map.of(KEY_MENSAJE, "Si el correo tiene cuenta, te enviamos un enlace para crear una contraseña nueva.", KEY_ESTADO, ESTADO_OK));
    }

    @PostMapping("/password/reset")
    public ResponseEntity<Map<String, Object>> restablecer(@Valid @RequestBody RestablecerRequest request, HttpServletRequest http) {
        String correo = passwordService.restablecer(request.getToken(), request.getPassword());
        seguridad.exito(correo);
        seguridad.registrar("CLAVE_RESTABLECIDA", correo, http, null);
        return ResponseEntity.ok(Map.of(KEY_MENSAJE, "Listo, ya puedes entrar con tu contraseña nueva.", KEY_ESTADO, ESTADO_OK));
    }

    @PostMapping("/password/change")
    public ResponseEntity<AuthResponse> cambiar(@Valid @RequestBody CambiarPasswordRequest request, Authentication authentication, HttpServletRequest http) {
        var user = passwordService.cambiar(authentication.getName(), request.getActual(), request.getNueva());
        seguridad.registrar("CLAVE_CAMBIADA", user.getCorreo(), http, null);
        String rol = authentication.getAuthorities().stream().findFirst()
                .map(a -> a.getAuthority().replace("ROLE_", "")).orElse("CLIENTE");
        // este dispositivo sigue con un token nuevo; los demás quedan fuera
        return ResponseEntity.ok(new AuthResponse(jwtService.generateToken(user, rol), user.getId(), user.getNombre(), user.getCorreo(), rol));
    }

    @PostMapping("/logout")
    public ResponseEntity<Map<String, Object>> logout(
            @RequestHeader(value = "Authorization", required = false) String authorizationHeader
    ) {
        if (authorizationHeader == null || !authorizationHeader.startsWith(BEARER_PREFIX)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(
                    Map.of(
                            KEY_MENSAJE, MENSAJE_TOKEN_REQUERIDO,
                            KEY_ESTADO, ESTADO_UNAUTHORIZED
                    )
            );
        }

        String token = authorizationHeader.substring(BEARER_PREFIX.length());

        try {
            jwtService.revokeToken(token);

            return ResponseEntity.ok(
                    Map.of(
                            KEY_MENSAJE, "Sesión cerrada correctamente",
                            KEY_ESTADO, ESTADO_OK
                    )
            );

        } catch (IllegalArgumentException exception) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(
                    Map.of(
                            KEY_MENSAJE, "Token inválido o expirado",
                            KEY_ESTADO, ESTADO_UNAUTHORIZED
                    )
            );
        }
    }

    @GetMapping("/me")
    public ResponseEntity<MeResponse> me(Authentication authentication) {

        String correo = authentication.getName();

        String rol = authentication.getAuthorities()
                .stream()
                .findFirst()
                .map(authority -> authority.getAuthority().replace("ROLE_", ""))
                .orElse("SIN_ROL");

        MeResponse response = new MeResponse(correo, rol);

        return ResponseEntity.ok(response);
    }

    @GetMapping("/validate")
    public ResponseEntity<Map<String, Object>> validateToken(
            @RequestHeader(value = "Authorization", required = false) String authorizationHeader
    ) {
        if (authorizationHeader == null || !authorizationHeader.startsWith(BEARER_PREFIX)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(
                    Map.of(
                            KEY_VALID, false,
                            KEY_MENSAJE, MENSAJE_TOKEN_REQUERIDO,
                            KEY_ESTADO, ESTADO_UNAUTHORIZED
                    )
            );
        }

        String token = authorizationHeader.substring(BEARER_PREFIX.length());

        if (!jwtService.isTokenValid(token) || !authService.isUserActive(jwtService.extractCorreo(token))
                || !authService.sesionVigente(jwtService.extractCorreo(token), jwtService.extractIssuedAt(token))) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(
                    Map.of(
                            KEY_VALID, false,
                            KEY_MENSAJE, MENSAJE_TOKEN_INVALIDO,
                            KEY_ESTADO, ESTADO_UNAUTHORIZED
                    )
            );
        }

        Map<String, Object> body = new LinkedHashMap<>();
        body.put(KEY_VALID, true);
        body.put("userId", jwtService.extractUserId(token));
        body.put("correo", jwtService.extractCorreo(token));
        body.put("rol", jwtService.extractRol(token));
        body.put(KEY_ESTADO, ESTADO_OK);

        return ResponseEntity.ok(body);
    }

    @GetMapping("/admin-test")
    public ResponseEntity<String> adminTest() {
        return ResponseEntity.ok("Acceso permitido para ADMINISTRADOR");
    }

    private static String mensajeBloqueo(long minutos) {
        return "Por seguridad bloqueamos los intentos con esta cuenta durante " + minutos + " minuto" + (minutos == 1 ? "" : "s")
                + ". Espera o recupera tu contraseña.";
    }
}
