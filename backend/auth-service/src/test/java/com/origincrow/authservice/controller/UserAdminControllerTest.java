package com.origincrow.authservice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.origincrow.authservice.dto.CreateEmployeeRequest;
import com.origincrow.authservice.dto.UserSummaryResponse;
import com.origincrow.authservice.exception.BusinessException;
import com.origincrow.authservice.service.JwtService;
import com.origincrow.authservice.service.interfaces.UserAdminService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UserAdminController.class)
@AutoConfigureMockMvc(addFilters = false)
class UserAdminControllerTest {

    private static final UsernamePasswordAuthenticationToken ADMIN =
            new UsernamePasswordAuthenticationToken("admin@origincrow.co", null, List.of());

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private UserAdminService userAdminService;

    @MockitoBean
    private JwtService jwtService;

    private UserSummaryResponse summary(String rol, String estado) {
        return new UserSummaryResponse(5L, "Cristian", "prod@origincrow.co", rol, estado, LocalDateTime.now());
    }

    @Test
    @DisplayName("GET /api/auth/users lista los usuarios")
    void listUsers() throws Exception {
        when(userAdminService.listUsers()).thenReturn(List.of(summary("PRODUCCION", "ACTIVO")));

        mockMvc.perform(get("/api/auth/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].rol").value("PRODUCCION"));
    }

    @Test
    @DisplayName("POST /api/auth/users crea un empleado")
    void createEmployee() throws Exception {
        when(userAdminService.createEmployee(any(CreateEmployeeRequest.class)))
                .thenReturn(summary("PRODUCCION", "ACTIVO"));

        mockMvc.perform(post("/api/auth/users")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CreateEmployeeRequest("Cristian", "prod@origincrow.co", "Clave12345", "PRODUCCION"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(5));
    }

    @Test
    @DisplayName("POST /api/auth/users valida la contraseña mínima")
    void createEmployeeValidatesPassword() throws Exception {
        mockMvc.perform(post("/api/auth/users")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CreateEmployeeRequest("Cristian", "prod@origincrow.co", "123", "PRODUCCION"))))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("PATCH /api/auth/users/{id}/role cambia el rol")
    void updateRole() throws Exception {
        when(userAdminService.updateRole(5L, "CALIDAD", "admin@origincrow.co"))
                .thenReturn(summary("CALIDAD", "ACTIVO"));

        mockMvc.perform(patch("/api/auth/users/5/role")
                        .principal(ADMIN)
                        .contentType(APPLICATION_JSON)
                        .content("{\"rol\":\"CALIDAD\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rol").value("CALIDAD"));
    }

    @Test
    @DisplayName("PATCH /api/auth/users/{id}/status rechaza estados no válidos")
    void updateStatusRejectsInvalidValue() throws Exception {
        mockMvc.perform(patch("/api/auth/users/5/status")
                        .principal(ADMIN)
                        .contentType(APPLICATION_JSON)
                        .content("{\"estado\":\"BORRADO\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Errores de negocio responden 400 con mensaje")
    void businessErrorReturns400() throws Exception {
        when(userAdminService.updateStatus(1L, "INACTIVO", "admin@origincrow.co"))
                .thenThrow(new BusinessException("No puede desactivar su propia cuenta"));

        mockMvc.perform(patch("/api/auth/users/1/status")
                        .principal(ADMIN)
                        .contentType(APPLICATION_JSON)
                        .content("{\"estado\":\"INACTIVO\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("No puede desactivar su propia cuenta"));
    }
}
