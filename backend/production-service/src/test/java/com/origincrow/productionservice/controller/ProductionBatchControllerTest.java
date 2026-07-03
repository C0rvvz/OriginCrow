package com.origincrow.productionservice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.origincrow.productionservice.dto.*;
import com.origincrow.productionservice.service.interfaces.ProductionBatchService;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ProductionBatchController.class)
class ProductionBatchControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private ProductionBatchService productionBatchService;

    @Test
    @DisplayName("POST /api/production-batches debe crear un lote de producción")
    void createProductionBatchShouldReturnBatch() throws Exception {
        ProductionBatchRequest request = buildRequest();

        when(productionBatchService.createProductionBatch(any(ProductionBatchRequest.class)))
                .thenReturn(buildResponse());

        mockMvc.perform(post("/api/production-batches")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.productId").value(11))
                .andExpect(jsonPath("$.collectionId").value(14))
                .andExpect(jsonPath("$.designId").value(14))
                .andExpect(jsonPath("$.cantidadTotal").value(5))
                .andExpect(jsonPath("$.estado").value("CREADO"))
                .andExpect(jsonPath("$.items[0].talla").value("M"))
                .andExpect(jsonPath("$.items[0].cantidad").value(3));

        Mockito.verify(productionBatchService).createProductionBatch(any(ProductionBatchRequest.class));
    }

    @Test
    @DisplayName("GET /api/production-batches debe listar lotes")
    void getAllProductionBatchesShouldReturnBatches() throws Exception {
        when(productionBatchService.getAllProductionBatches())
                .thenReturn(List.of(buildResponse()));

        mockMvc.perform(get("/api/production-batches"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].cantidadTotal").value(5))
                .andExpect(jsonPath("$[0].estado").value("CREADO"));

        Mockito.verify(productionBatchService).getAllProductionBatches();
    }

    @Test
    @DisplayName("GET /api/production-batches/{id} debe retornar lote por ID")
    void getProductionBatchByIdShouldReturnBatch() throws Exception {
        when(productionBatchService.getProductionBatchById(1L))
                .thenReturn(buildResponse());

        mockMvc.perform(get("/api/production-batches/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.cantidadTotal").value(5));

        Mockito.verify(productionBatchService).getProductionBatchById(1L);
    }

    @Test
    @DisplayName("GET /api/production-batches/collection/{collectionId} debe listar lotes por colección")
    void getProductionBatchesByCollectionIdShouldReturnBatches() throws Exception {
        when(productionBatchService.getProductionBatchesByCollectionId(14L))
                .thenReturn(List.of(buildResponse()));

        mockMvc.perform(get("/api/production-batches/collection/14"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].collectionId").value(14));

        Mockito.verify(productionBatchService).getProductionBatchesByCollectionId(14L);
    }

    @Test
    @DisplayName("GET /api/production-batches/estado/{estado} debe listar lotes por estado")
    void getProductionBatchesByEstadoShouldReturnBatches() throws Exception {
        when(productionBatchService.getProductionBatchesByEstado("CREADO"))
                .thenReturn(List.of(buildResponse()));

        mockMvc.perform(get("/api/production-batches/estado/CREADO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].estado").value("CREADO"));

        Mockito.verify(productionBatchService).getProductionBatchesByEstado("CREADO");
    }

    private ProductionBatchRequest buildRequest() {
        return ProductionBatchRequest.builder()
                .productId(11L)
                .collectionId(14L)
                .designId(14L)
                .responsable("Operario de producción")
                .observaciones("Lote dentro del límite por producto")
                .items(List.of(
                        ProductionBatchItemRequest.builder()
                                .talla("M")
                                .color("Negro")
                                .cantidad(3)
                                .build(),
                        ProductionBatchItemRequest.builder()
                                .talla("L")
                                .color("Negro")
                                .cantidad(2)
                                .build()
                ))
                .build();
    }

    private ProductionBatchResponse buildResponse() {
        return ProductionBatchResponse.builder()
                .id(1L)
                .productId(11L)
                .collectionId(14L)
                .designId(14L)
                .cantidadTotal(5)
                .estado("CREADO")
                .responsable("Operario de producción")
                .observaciones("Lote dentro del límite por producto")
                .fechaCreacion(LocalDateTime.now())
                .fechaActualizacion(LocalDateTime.now())
                .items(List.of(
                        ProductionBatchItemResponse.builder()
                                .id(1L)
                                .talla("M")
                                .color("Negro")
                                .cantidad(3)
                                .build(),
                        ProductionBatchItemResponse.builder()
                                .id(2L)
                                .talla("L")
                                .color("Negro")
                                .cantidad(2)
                                .build()
                ))
                .build();
    }
}