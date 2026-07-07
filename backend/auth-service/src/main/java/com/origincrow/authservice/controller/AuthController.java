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

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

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
        if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(
                    Map.of(
                            "mensaje", "Token de autorización requerido",
                            "estado", 401
                    )
            );
        }

        String token = authorizationHeader.substring(7);

        try {
            jwtService.revokeToken(token);

            return ResponseEntity.ok(
                    Map.of(
                            "mensaje", "Sesión cerrada correctamente",
                            "estado", 200
                    )
            );

        } catch (IllegalArgumentException exception) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(
                    Map.of(
                            "mensaje", "Token inválido o expirado",
                            "estado", 401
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
        if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(
                    Map.of(
                            "valid", false,
                            "mensaje", "Token de autorización requerido",
                            "estado", 401
                    )
            );
        }

        String token = authorizationHeader.substring(7);

        if (!jwtService.isTokenValid(token)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(
                    Map.of(
                            "valid", false,
                            "mensaje", "Token inválido, expirado o revocado",
                            "estado", 401
                    )
            );
        }

        return ResponseEntity.ok(
                Map.of(
                        "valid", true,
                        "correo", jwtService.extractCorreo(token),
                        "rol", jwtService.extractRol(token),
                        "estado", 200
                )
        );
    }

    @GetMapping("/admin-test")
    public ResponseEntity<String> adminTest() {
        return ResponseEntity.ok("Acceso permitido para ADMINISTRADOR");
    }
}