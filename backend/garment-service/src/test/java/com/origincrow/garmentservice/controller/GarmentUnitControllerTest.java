package com.origincrow.garmentservice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.origincrow.garmentservice.dto.GarmentUnitRequest;
import com.origincrow.garmentservice.dto.GarmentUnitResponse;
import com.origincrow.garmentservice.dto.GarmentUnitUpdateRequest;
import com.origincrow.garmentservice.service.interfaces.GarmentUnitService;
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
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(GarmentUnitController.class)
class GarmentUnitControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private GarmentUnitService garmentUnitService;

    @Test
    @DisplayName("POST /api/garment-units debe crear una prenda")
    void createGarmentUnitShouldReturnGarmentUnit() throws Exception {
        GarmentUnitRequest request = buildRequest();

        when(garmentUnitService.createGarmentUnit(any(GarmentUnitRequest.class)))
                .thenReturn(buildResponse());

        mockMvc.perform(post("/api/garment-units")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.productId").value(1))
                .andExpect(jsonPath("$.collectionId").value(1))
                .andExpect(jsonPath("$.productionBatchId").value(1))
                .andExpect(jsonPath("$.designId").value(1))
                .andExpect(jsonPath("$.numeroEdicion").value(1))
                .andExpect(jsonPath("$.talla").value("M"))
                .andExpect(jsonPath("$.color").value("Vinotinto"))
                .andExpect(jsonPath("$.estadoProduccion").value("CREADA"))
                .andExpect(jsonPath("$.estadoComercial").value("NO_DISPONIBLE"))
                .andExpect(jsonPath("$.ubicacionActual").value("BODEGA"));

        Mockito.verify(garmentUnitService).createGarmentUnit(any(GarmentUnitRequest.class));
    }

    @Test
    @DisplayName("GET /api/garment-units debe listar prendas")
    void getAllGarmentUnitsShouldReturnGarmentUnits() throws Exception {
        when(garmentUnitService.getAllGarmentUnits())
                .thenReturn(List.of(buildResponse()));

        mockMvc.perform(get("/api/garment-units"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].talla").value("M"));

        Mockito.verify(garmentUnitService).getAllGarmentUnits();
    }

    @Test
    @DisplayName("GET /api/garment-units/{id} debe retornar una prenda")
    void getGarmentUnitByIdShouldReturnGarmentUnit() throws Exception {
        when(garmentUnitService.getGarmentUnitById(1L))
                .thenReturn(buildResponse());

        mockMvc.perform(get("/api/garment-units/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.estadoProduccion").value("CREADA"));

        Mockito.verify(garmentUnitService).getGarmentUnitById(1L);
    }

    @Test
    @DisplayName("GET /api/garment-units/product/{productId} debe listar prendas por producto")
    void getGarmentUnitsByProductShouldReturnGarmentUnits() throws Exception {
        when(garmentUnitService.getGarmentUnitsByProduct(1L))
                .thenReturn(List.of(buildResponse()));

        mockMvc.perform(get("/api/garment-units/product/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].productId").value(1));

        Mockito.verify(garmentUnitService).getGarmentUnitsByProduct(1L);
    }

    @Test
    @DisplayName("GET /api/garment-units/collection/{collectionId} debe listar prendas por colección")
    void getGarmentUnitsByCollectionShouldReturnGarmentUnits() throws Exception {
        when(garmentUnitService.getGarmentUnitsByCollection(1L))
                .thenReturn(List.of(buildResponse()));

        mockMvc.perform(get("/api/garment-units/collection/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].collectionId").value(1));

        Mockito.verify(garmentUnitService).getGarmentUnitsByCollection(1L);
    }

    @Test
    @DisplayName("GET /api/garment-units/design/{designId} debe listar prendas por diseño")
    void getGarmentUnitsByDesignShouldReturnGarmentUnits() throws Exception {
        when(garmentUnitService.getGarmentUnitsByDesign(1L))
                .thenReturn(List.of(buildResponse()));

        mockMvc.perform(get("/api/garment-units/design/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].designId").value(1));

        Mockito.verify(garmentUnitService).getGarmentUnitsByDesign(1L);
    }

    @Test
    @DisplayName("GET /api/garment-units/estado-comercial/{estadoComercial} debe listar prendas por estado comercial")
    void getGarmentUnitsByEstadoComercialShouldReturnGarmentUnits() throws Exception {
        when(garmentUnitService.getGarmentUnitsByEstadoComercial("NO_DISPONIBLE"))
                .thenReturn(List.of(buildResponse()));

        mockMvc.perform(get("/api/garment-units/estado-comercial/NO_DISPONIBLE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].estadoComercial").value("NO_DISPONIBLE"));

        Mockito.verify(garmentUnitService).getGarmentUnitsByEstadoComercial("NO_DISPONIBLE");
    }

    @Test
    @DisplayName("GET /api/garment-units/estado-produccion/{estadoProduccion} debe listar prendas por estado de producción")
    void getGarmentUnitsByEstadoProduccionShouldReturnGarmentUnits() throws Exception {
        when(garmentUnitService.getGarmentUnitsByEstadoProduccion("CREADA"))
                .thenReturn(List.of(buildResponse()));

        mockMvc.perform(get("/api/garment-units/estado-produccion/CREADA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].estadoProduccion").value("CREADA"));

        Mockito.verify(garmentUnitService).getGarmentUnitsByEstadoProduccion("CREADA");
    }

    @Test
    @DisplayName("PATCH /api/garment-units/{id}/status debe actualizar estado de prenda")
    void updateGarmentUnitStatusShouldReturnUpdatedGarmentUnit() throws Exception {
        GarmentUnitUpdateRequest request = new GarmentUnitUpdateRequest();
        request.setEstadoProduccion("APROBADA");
        request.setEstadoComercial("DISPONIBLE");
        request.setUbicacionActual("TIENDA_FISICA");

        GarmentUnitResponse response = new GarmentUnitResponse(
                1L,
                1L,
                1L,
                1L,
                1L,
                1,
                "M",
                "Vinotinto",
                "APROBADA",
                "DISPONIBLE",
                "TIENDA_FISICA",
                LocalDateTime.now(),
                LocalDateTime.now()
        );

        when(garmentUnitService.updateGarmentUnitStatus(anyLong(), any(GarmentUnitUpdateRequest.class)))
                .thenReturn(response);

        mockMvc.perform(patch("/api/garment-units/1/status")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estadoProduccion").value("APROBADA"))
                .andExpect(jsonPath("$.estadoComercial").value("DISPONIBLE"))
                .andExpect(jsonPath("$.ubicacionActual").value("TIENDA_FISICA"));

        Mockito.verify(garmentUnitService)
                .updateGarmentUnitStatus(anyLong(), any(GarmentUnitUpdateRequest.class));
    }

    @Test
    @DisplayName("GET /api/garment-units/production-batch/{productionBatchId} debe listar prendas por lote")
    void getGarmentUnitsByProductionBatchShouldReturnGarmentUnits() throws Exception {
        when(garmentUnitService.getGarmentUnitsByProductionBatchId(1L))
                .thenReturn(List.of(buildResponse()));

        mockMvc.perform(get("/api/garment-units/production-batch/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].productionBatchId").value(1))
                .andExpect(jsonPath("$[0].estadoProduccion").value("CREADA"))
                .andExpect(jsonPath("$[0].estadoComercial").value("NO_DISPONIBLE"));

        Mockito.verify(garmentUnitService).getGarmentUnitsByProductionBatchId(1L);
    }

    private GarmentUnitRequest buildRequest() {
        GarmentUnitRequest request = new GarmentUnitRequest();
        request.setProductId(1L);
        request.setCollectionId(1L);
        request.setProductionBatchId(1L);
        request.setDesignId(1L);
        request.setNumeroEdicion(1);
        request.setTalla("M");
        request.setColor("Vinotinto");
        request.setUbicacionActual("BODEGA");
        return request;
    }

    private GarmentUnitResponse buildResponse() {
        return new GarmentUnitResponse(
                1L,
                1L,
                1L,
                1L,
                1L,
                1,
                "M",
                "Vinotinto",
                "CREADA",
                "NO_DISPONIBLE",
                "BODEGA",
                LocalDateTime.now(),
                LocalDateTime.now()
        );
    }
}