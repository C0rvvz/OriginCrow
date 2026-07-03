package com.origincrow.catalogservice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.origincrow.catalogservice.dto.CollectionRequest;
import com.origincrow.catalogservice.dto.CollectionResponse;
import com.origincrow.catalogservice.service.interfaces.CollectionService;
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

@WebMvcTest(CollectionController.class)
class CollectionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private CollectionService collectionService;

    @Test
    @DisplayName("POST /api/collections debe crear una colección")
    void createCollectionShouldReturnCollection() throws Exception {
        CollectionRequest request = buildRequest();

        when(collectionService.createCollection(any(CollectionRequest.class)))
                .thenReturn(buildResponse());

        mockMvc.perform(post("/api/collections")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.nombre").value("Origen Cuervo 2026"))
                .andExpect(jsonPath("$.descripcion").value("Primera colección urbana premium"))
                .andExpect(jsonPath("$.limiteUnidades").value(100))
                .andExpect(jsonPath("$.estado").value("ACTIVA"));

        Mockito.verify(collectionService).createCollection(any(CollectionRequest.class));
    }

    @Test
    @DisplayName("GET /api/collections debe listar colecciones")
    void getAllCollectionsShouldReturnCollections() throws Exception {
        when(collectionService.getAllCollections())
                .thenReturn(List.of(buildResponse()));

        mockMvc.perform(get("/api/collections"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].nombre").value("Origen Cuervo 2026"))
                .andExpect(jsonPath("$[0].estado").value("ACTIVA"));

        Mockito.verify(collectionService).getAllCollections();
    }

    @Test
    @DisplayName("GET /api/collections/{id} debe retornar colección por ID")
    void getCollectionByIdShouldReturnCollection() throws Exception {
        when(collectionService.getCollectionById(1L))
                .thenReturn(buildResponse());

        mockMvc.perform(get("/api/collections/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.nombre").value("Origen Cuervo 2026"));

        Mockito.verify(collectionService).getCollectionById(1L);
    }

    private CollectionRequest buildRequest() {
        CollectionRequest request = new CollectionRequest();
        request.setNombre("Origen Cuervo 2026");
        request.setDescripcion("Primera colección urbana premium");
        request.setFechaLanzamiento(LocalDateTime.now());
        request.setLimiteUnidades(100);
        return request;
    }

    private CollectionResponse buildResponse() {
        return new CollectionResponse(
                1L,
                "Origen Cuervo 2026",
                "Primera colección urbana premium",
                LocalDateTime.now(),
                "ACTIVA",
                LocalDateTime.now(),
                100
        );
    }
}