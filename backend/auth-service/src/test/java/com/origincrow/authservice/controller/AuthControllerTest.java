package com.origincrow.authservice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.origincrow.authservice.dto.AuthResponse;
import com.origincrow.authservice.dto.LoginRequest;
import com.origincrow.authservice.dto.RegisterRequest;
import com.origincrow.authservice.service.JwtService;
import com.origincrow.authservice.service.interfaces.AuthService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AuthController.class)
@AutoConfigureMockMvc(addFilters = false)
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private com.origincrow.authservice.service.SocialAuthService socialAuthService;

    @MockitoBean
    private com.origincrow.authservice.service.PasswordService passwordService;

    @MockitoBean
    private com.origincrow.authservice.service.SeguridadService seguridadService;

    @MockitoBean
    private com.origincrow.authservice.service.CaptchaService captchaService;

    @MockitoBean
    private com.origincrow.authservice.service.VerificacionCorreoService verificacionService;

    @Test
    @DisplayName("POST /api/auth/register debe registrar usuario")
    void registerShouldReturnAuthResponse() throws Exception {
        RegisterRequest request = buildRegisterRequest();

        com.origincrow.authservice.entity.AppUser creado = new com.origincrow.authservice.entity.AppUser();
        creado.setId(1L);
        creado.setCorreo("cliente@origincrow.com");
        when(authService.register(any(RegisterRequest.class))).thenReturn(creado);

        mockMvc.perform(post("/api/auth/register")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").doesNotExist())
                .andExpect(jsonPath("$.verificacion").value("PENDIENTE"))
                .andExpect(jsonPath("$.correo").value("cliente@origincrow.com"));

        Mockito.verify(authService).register(any(RegisterRequest.class));
        Mockito.verify(verificacionService).enviar(creado);
        Mockito.verify(captchaService).validar(any(), any());
    }

    @Test
    @DisplayName("POST /api/auth/login debe iniciar sesión")
    void loginShouldReturnAuthResponse() throws Exception {
        LoginRequest request = buildLoginRequest();

        when(authService.login(any(LoginRequest.class)))
                .thenReturn(buildResponse());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("jwt-token-test"))
                .andExpect(jsonPath("$.userId").value(1))
                .andExpect(jsonPath("$.nombre").value("Juan Cliente"))
                .andExpect(jsonPath("$.correo").value("cliente@origincrow.com"))
                .andExpect(jsonPath("$.rol").value("CLIENTE"));

        Mockito.verify(authService).login(any(LoginRequest.class));
    }

    @Test
    @DisplayName("POST /api/auth/register rechaza contraseñas de menos de 8 caracteres")
    void registerShouldRejectShortPassword() throws Exception {
        RegisterRequest request = buildRegisterRequest();
        request.setPassword("corta1");

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/auth/register")
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .content(new com.fasterxml.jackson.databind.ObjectMapper()
                                .registerModule(new com.fasterxml.jackson.datatype.jsr310.JavaTimeModule())
                                .writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        Mockito.verify(authService, Mockito.never()).register(any(RegisterRequest.class));
    }

    private RegisterRequest buildRegisterRequest() {
        RegisterRequest request = new RegisterRequest();
        request.setNombre("Juan Cliente");
        request.setCorreo("cliente@origincrow.com");
        request.setPassword("Password123");
        request.setFechaNacimiento(LocalDate.of(2000, 1, 1));
        request.setUbicacion("Medellín");
        return request;
    }

    private LoginRequest buildLoginRequest() {
        LoginRequest request = new LoginRequest();
        request.setCorreo("cliente@origincrow.com");
        request.setPassword("Password123");
        return request;
    }

    private AuthResponse buildResponse() {
        return new AuthResponse(
                "jwt-token-test",
                1L,
                "Juan Cliente",
                "cliente@origincrow.com",
                "CLIENTE"
        );
    }

    @Test
    @DisplayName("GET /api/auth/validate devuelve userId, correo y rol")
    void validateShouldReturnUserData() throws Exception {
        when(jwtService.isTokenValid("token-ok")).thenReturn(true);
        when(jwtService.extractCorreo("token-ok")).thenReturn("cliente@origincrow.com");
        when(jwtService.extractRol("token-ok")).thenReturn("CLIENTE");
        when(jwtService.extractUserId("token-ok")).thenReturn(7L);
        when(authService.isUserActive("cliente@origincrow.com")).thenReturn(true);
        when(authService.sesionVigente(org.mockito.ArgumentMatchers.eq("cliente@origincrow.com"), org.mockito.ArgumentMatchers.any())).thenReturn(true);

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/auth/validate")
                        .header("Authorization", "Bearer token-ok"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true))
                .andExpect(jsonPath("$.userId").value(7))
                .andExpect(jsonPath("$.rol").value("CLIENTE"));
    }

    @Test
    @DisplayName("GET /api/auth/validate rechaza tokens de usuarios inactivos")
    void validateShouldRejectInactiveUser() throws Exception {
        when(jwtService.isTokenValid("token-inactivo")).thenReturn(true);
        when(jwtService.extractCorreo("token-inactivo")).thenReturn("ex@origincrow.com");
        when(authService.isUserActive("ex@origincrow.com")).thenReturn(false);

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/auth/validate")
                        .header("Authorization", "Bearer token-inactivo"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.valid").value(false));
    }
}
