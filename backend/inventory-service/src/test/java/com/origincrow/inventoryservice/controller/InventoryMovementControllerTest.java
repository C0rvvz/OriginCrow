package com.origincrow.inventoryservice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.origincrow.inventoryservice.dto.InventoryMovementRequest;
import com.origincrow.inventoryservice.dto.InventoryMovementResponse;
import com.origincrow.inventoryservice.service.interfaces.InventoryMovementService;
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

@WebMvcTest(InventoryMovementController.class)
class InventoryMovementControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private InventoryMovementService inventoryMovementService;

    @Test
    @DisplayName("POST /api/inventory-movements debe crear un movimiento de inventario")
    void createInventoryMovementShouldReturnMovement() throws Exception {
        InventoryMovementRequest request = buildRequest();
        InventoryMovementResponse response = buildResponse();

        when(inventoryMovementService.createInventoryMovement(any(InventoryMovementRequest.class)))
                .thenReturn(response);

        mockMvc.perform(post("/api/inventory-movements")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.garmentUnitId").value(1))
                .andExpect(jsonPath("$.tipoMovimiento").value("TRASLADO"))
                .andExpect(jsonPath("$.ubicacionOrigen").value("BODEGA"))
                .andExpect(jsonPath("$.ubicacionDestino").value("TIENDA_FISICA"))
                .andExpect(jsonPath("$.estadoInventario").value("DISPONIBLE"))
                .andExpect(jsonPath("$.responsableId").value(1));

        Mockito.verify(inventoryMovementService)
                .createInventoryMovement(any(InventoryMovementRequest.class));
    }

    @Test
    @DisplayName("GET /api/inventory-movements debe listar movimientos")
    void getAllInventoryMovementsShouldReturnMovements() throws Exception {
        when(inventoryMovementService.getAllInventoryMovements())
                .thenReturn(List.of(buildResponse()));

        mockMvc.perform(get("/api/inventory-movements"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].estadoInventario").value("DISPONIBLE"));

        Mockito.verify(inventoryMovementService).getAllInventoryMovements();
    }

    @Test
    @DisplayName("GET /api/inventory-movements/{id} debe retornar un movimiento")
    void getInventoryMovementByIdShouldReturnMovement() throws Exception {
        when(inventoryMovementService.getInventoryMovementById(1L))
                .thenReturn(buildResponse());

        mockMvc.perform(get("/api/inventory-movements/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.ubicacionDestino").value("TIENDA_FISICA"));

        Mockito.verify(inventoryMovementService).getInventoryMovementById(1L);
    }

    @Test
    @DisplayName("GET /api/inventory-movements/garment-unit/{garmentUnitId} debe listar movimientos por prenda")
    void getInventoryMovementsByGarmentUnitShouldReturnMovements() throws Exception {
        when(inventoryMovementService.getInventoryMovementsByGarmentUnit(1L))
                .thenReturn(List.of(buildResponse()));

        mockMvc.perform(get("/api/inventory-movements/garment-unit/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].garmentUnitId").value(1));

        Mockito.verify(inventoryMovementService).getInventoryMovementsByGarmentUnit(1L);
    }

    @Test
    @DisplayName("GET /api/inventory-movements/tipo/{tipoMovimiento} debe listar movimientos por tipo")
    void getInventoryMovementsByTipoMovimientoShouldReturnMovements() throws Exception {
        when(inventoryMovementService.getInventoryMovementsByTipoMovimiento("TRASLADO"))
                .thenReturn(List.of(buildResponse()));

        mockMvc.perform(get("/api/inventory-movements/tipo/TRASLADO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].tipoMovimiento").value("TRASLADO"));

        Mockito.verify(inventoryMovementService).getInventoryMovementsByTipoMovimiento("TRASLADO");
    }

    @Test
    @DisplayName("GET /api/inventory-movements/estado/{estadoInventario} debe listar movimientos por estado")
    void getInventoryMovementsByEstadoInventarioShouldReturnMovements() throws Exception {
        when(inventoryMovementService.getInventoryMovementsByEstadoInventario("DISPONIBLE"))
                .thenReturn(List.of(buildResponse()));

        mockMvc.perform(get("/api/inventory-movements/estado/DISPONIBLE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].estadoInventario").value("DISPONIBLE"));

        Mockito.verify(inventoryMovementService).getInventoryMovementsByEstadoInventario("DISPONIBLE");
    }

    @Test
    @DisplayName("GET /api/inventory-movements/ubicacion/{ubicacionDestino} debe listar movimientos por ubicación destino")
    void getInventoryMovementsByUbicacionDestinoShouldReturnMovements() throws Exception {
        when(inventoryMovementService.getInventoryMovementsByUbicacionDestino("TIENDA_FISICA"))
                .thenReturn(List.of(buildResponse()));

        mockMvc.perform(get("/api/inventory-movements/ubicacion/TIENDA_FISICA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].ubicacionDestino").value("TIENDA_FISICA"));

        Mockito.verify(inventoryMovementService).getInventoryMovementsByUbicacionDestino("TIENDA_FISICA");
    }

    private InventoryMovementRequest buildRequest() {
        InventoryMovementRequest request = new InventoryMovementRequest();
        request.setGarmentUnitId(1L);
        request.setTipoMovimiento("TRASLADO");
        request.setUbicacionOrigen("BODEGA");
        request.setUbicacionDestino("TIENDA_FISICA");
        request.setEstadoInventario("DISPONIBLE");
        request.setResponsableId(1L);
        request.setObservacion("Prenda trasladada a tienda física");
        return request;
    }

    private InventoryMovementResponse buildResponse() {
        return new InventoryMovementResponse(
                1L,
                1L,
                "TRASLADO",
                "BODEGA",
                "TIENDA_FISICA",
                "DISPONIBLE",
                1L,
                "Prenda trasladada a tienda física",
                LocalDateTime.now()
        );
    }
}