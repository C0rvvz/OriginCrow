package com.origincrow.authservice.controller;

import com.origincrow.authservice.dto.AuthResponse;
import com.origincrow.authservice.dto.LoginRequest;
import com.origincrow.authservice.dto.RegisterRequest;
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

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        AuthResponse response = authService.register(request);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        AuthResponse response = authService.login(request);
        return ResponseEntity.ok(response);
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

        if (!jwtService.isTokenValid(token) || !authService.isUserActive(jwtService.extractCorreo(token))) {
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
}