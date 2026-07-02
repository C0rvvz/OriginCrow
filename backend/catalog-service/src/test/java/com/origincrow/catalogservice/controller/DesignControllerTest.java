package com.origincrow.catalogservice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.origincrow.catalogservice.dto.DesignRequest;
import com.origincrow.catalogservice.dto.DesignResponse;
import com.origincrow.catalogservice.service.interfaces.DesignService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(DesignController.class)
class DesignControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private DesignService designService;

    @Test
    @DisplayName("POST /api/designs debe crear un diseño")
    void createDesignShouldReturnDesign() throws Exception {
        DesignRequest request = buildRequest();

        when(designService.createDesign(any(DesignRequest.class)))
                .thenReturn(buildResponse());

        mockMvc.perform(post("/api/designs")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.nombre").value("Cuervo Vinotinto Premium"))
                .andExpect(jsonPath("$.colorPrincipal").value("Vinotinto"))
                .andExpect(jsonPath("$.estado").value("ACTIVO"))
                .andExpect(jsonPath("$.collectionId").value(1))
                .andExpect(jsonPath("$.collectionNombre").value("Origen Cuervo 2026"));

        Mockito.verify(designService).createDesign(any(DesignRequest.class));
    }

    @Test
    @DisplayName("GET /api/designs debe listar diseños")
    void getAllDesignsShouldReturnDesigns() throws Exception {
        when(designService.getAllDesigns())
                .thenReturn(List.of(buildResponse()));

        mockMvc.perform(get("/api/designs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].nombre").value("Cuervo Vinotinto Premium"))
                .andExpect(jsonPath("$[0].estado").value("ACTIVO"));

        Mockito.verify(designService).getAllDesigns();
    }

    @Test
    @DisplayName("GET /api/designs/{id} debe retornar diseño por ID")
    void getDesignByIdShouldReturnDesign() throws Exception {
        when(designService.getDesignById(1L))
                .thenReturn(buildResponse());

        mockMvc.perform(get("/api/designs/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.nombre").value("Cuervo Vinotinto Premium"));

        Mockito.verify(designService).getDesignById(1L);
    }

    @Test
    @DisplayName("GET /api/designs/collection/{collectionId} debe listar diseños por colección")
    void getDesignsByCollectionShouldReturnDesigns() throws Exception {
        when(designService.getDesignsByCollection(1L))
                .thenReturn(List.of(buildResponse()));

        mockMvc.perform(get("/api/designs/collection/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].collectionId").value(1))
                .andExpect(jsonPath("$[0].collectionNombre").value("Origen Cuervo 2026"));

        Mockito.verify(designService).getDesignsByCollection(1L);
    }

    private DesignRequest buildRequest() {
        DesignRequest request = new DesignRequest();
        request.setNombre("Cuervo Vinotinto Premium");
        request.setDescripcion("Diseño principal de Origin Crow");
        request.setImagenUrl("https://storage.origincrow.com/designs/cuervo.png");
        request.setColorPrincipal("Vinotinto");
        request.setCollectionId(1L);
        return request;
    }

    private DesignResponse buildResponse() {
        return new DesignResponse(
                1L,
                "Cuervo Vinotinto Premium",
                "Diseño principal de Origin Crow",
                "https://storage.origincrow.com/designs/cuervo.png",
                "Vinotinto",
                "ACTIVO",
                LocalDateTime.now(),
                1L,
                "Origen Cuervo 2026"
        );
    }
}