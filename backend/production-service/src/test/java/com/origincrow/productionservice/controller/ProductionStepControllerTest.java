package com.origincrow.productionservice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.origincrow.productionservice.dto.ProductionStepRequest;
import com.origincrow.productionservice.dto.ProductionStepResponse;
import com.origincrow.productionservice.dto.ProductionStepUpdateRequest;
import com.origincrow.productionservice.service.interfaces.ProductionStepService;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ProductionStepController.class)
class ProductionStepControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private ProductionStepService productionStepService;

    @Test
    @DisplayName("POST /api/production-steps debe crear un paso de producción")
    void createProductionStepShouldReturnStep() throws Exception {
        ProductionStepRequest request = buildRequest();
        ProductionStepResponse response = buildResponse();

        when(productionStepService.createProductionStep(any(ProductionStepRequest.class)))
                .thenReturn(response);

        mockMvc.perform(post("/api/production-steps")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.garmentUnitId").value(1))
                .andExpect(jsonPath("$.nombrePaso").value("ESTAMPADO"))
                .andExpect(jsonPath("$.estado").value("PENDIENTE"))
                .andExpect(jsonPath("$.responsableId").value(1));

        Mockito.verify(productionStepService)
                .createProductionStep(any(ProductionStepRequest.class));
    }

    @Test
    @DisplayName("GET /api/production-steps debe listar pasos")
    void getAllProductionStepsShouldReturnSteps() throws Exception {
        when(productionStepService.getAllProductionSteps())
                .thenReturn(List.of(buildResponse()));

        mockMvc.perform(get("/api/production-steps"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].nombrePaso").value("ESTAMPADO"));

        Mockito.verify(productionStepService).getAllProductionSteps();
    }

    @Test
    @DisplayName("GET /api/production-steps/{id} debe retornar un paso")
    void getProductionStepByIdShouldReturnStep() throws Exception {
        when(productionStepService.getProductionStepById(1L))
                .thenReturn(buildResponse());

        mockMvc.perform(get("/api/production-steps/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.estado").value("PENDIENTE"));

        Mockito.verify(productionStepService).getProductionStepById(1L);
    }

    @Test
    @DisplayName("GET /api/production-steps/garment-unit/{garmentUnitId} debe listar pasos por prenda")
    void getProductionStepsByGarmentUnitShouldReturnSteps() throws Exception {
        when(productionStepService.getProductionStepsByGarmentUnit(1L))
                .thenReturn(List.of(buildResponse()));

        mockMvc.perform(get("/api/production-steps/garment-unit/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].garmentUnitId").value(1));

        Mockito.verify(productionStepService).getProductionStepsByGarmentUnit(1L);
    }

    @Test
    @DisplayName("GET /api/production-steps/estado/{estado} debe listar pasos por estado")
    void getProductionStepsByEstadoShouldReturnSteps() throws Exception {
        when(productionStepService.getProductionStepsByEstado("PENDIENTE"))
                .thenReturn(List.of(buildResponse()));

        mockMvc.perform(get("/api/production-steps/estado/PENDIENTE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].estado").value("PENDIENTE"));

        Mockito.verify(productionStepService).getProductionStepsByEstado("PENDIENTE");
    }

    @Test
    @DisplayName("PATCH /api/production-steps/{id} debe actualizar un paso")
    void updateProductionStepShouldReturnUpdatedStep() throws Exception {
        ProductionStepUpdateRequest request = buildUpdateRequest();

        ProductionStepResponse response = new ProductionStepResponse(
                1L,
                1L,
                "ESTAMPADO",
                "EN_PROCESO",
                "Estampado iniciado",
                2L,
                LocalDateTime.now(),
                null,
                true
        );

        when(productionStepService.updateProductionStep(any(Long.class), any(ProductionStepUpdateRequest.class)))
                .thenReturn(response);

        mockMvc.perform(patch("/api/production-steps/1")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("EN_PROCESO"))
                .andExpect(jsonPath("$.observacion").value("Estampado iniciado"))
                .andExpect(jsonPath("$.responsableId").value(2));

        Mockito.verify(productionStepService)
                .updateProductionStep(any(Long.class), any(ProductionStepUpdateRequest.class));
    }

    @Test
    @DisplayName("PATCH /api/production-steps/{id}/complete debe completar un paso")
    void completeProductionStepShouldReturnCompletedStep() throws Exception {
        ProductionStepUpdateRequest request = new ProductionStepUpdateRequest();
        request.setObservacion("Estampado realizado correctamente");
        request.setResponsableId(2L);

        ProductionStepResponse response = new ProductionStepResponse(
                1L,
                1L,
                "ESTAMPADO",
                "COMPLETADO",
                "Estampado realizado correctamente",
                2L,
                LocalDateTime.now(),
                LocalDateTime.now(),
                true
        );

        when(productionStepService.completeProductionStep(any(Long.class), any(ProductionStepUpdateRequest.class)))
                .thenReturn(response);

        mockMvc.perform(patch("/api/production-steps/1/complete")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("COMPLETADO"))
                .andExpect(jsonPath("$.observacion").value("Estampado realizado correctamente"))
                .andExpect(jsonPath("$.responsableId").value(2));

        Mockito.verify(productionStepService)
                .completeProductionStep(any(Long.class), any(ProductionStepUpdateRequest.class));
    }

    private ProductionStepRequest buildRequest() {
        ProductionStepRequest request = new ProductionStepRequest();
        request.setGarmentUnitId(1L);
        request.setNombrePaso("ESTAMPADO");
        request.setObservacion("Paso inicial de estampado");
        request.setResponsableId(1L);
        return request;
    }

    private ProductionStepUpdateRequest buildUpdateRequest() {
        ProductionStepUpdateRequest request = new ProductionStepUpdateRequest();
        request.setEstado("EN_PROCESO");
        request.setObservacion("Estampado iniciado");
        request.setResponsableId(2L);
        return request;
    }

    private ProductionStepResponse buildResponse() {
        return new ProductionStepResponse(
                1L,
                1L,
                "ESTAMPADO",
                "PENDIENTE",
                "Paso inicial de estampado",
                1L,
                LocalDateTime.now(),
                null,
                true
        );
    }
}