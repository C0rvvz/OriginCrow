package com.origincrow.salesservice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.origincrow.salesservice.dto.SaleRequest;
import com.origincrow.salesservice.dto.SaleResponse;
import com.origincrow.salesservice.service.interfaces.SaleService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(SaleController.class)
class SaleControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private SaleService saleService;

    @Test
    @DisplayName("POST /api/sales debe crear una venta")
    void createSaleShouldReturnSale() throws Exception {
        SaleRequest request = buildRequest();
        SaleResponse response = buildResponse();

        when(saleService.createSale(any(SaleRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/sales")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.garmentUnitId").value(1))
                .andExpect(jsonPath("$.customerId").value(1))
                .andExpect(jsonPath("$.canalVenta").value("TIENDA_FISICA"))
                .andExpect(jsonPath("$.metodoPago").value("EFECTIVO"))
                .andExpect(jsonPath("$.estadoPago").value("APROBADO"))
                .andExpect(jsonPath("$.total").value(120000));

        Mockito.verify(saleService).createSale(any(SaleRequest.class));
    }

    @Test
    @DisplayName("GET /api/sales debe listar ventas")
    void getAllSalesShouldReturnSales() throws Exception {
        when(saleService.getAllSales()).thenReturn(List.of(buildResponse()));

        mockMvc.perform(get("/api/sales"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].estadoPago").value("APROBADO"));

        Mockito.verify(saleService).getAllSales();
    }

    @Test
    @DisplayName("GET /api/sales/{id} debe retornar una venta")
    void getSaleByIdShouldReturnSale() throws Exception {
        when(saleService.getSaleById(1L)).thenReturn(buildResponse());

        mockMvc.perform(get("/api/sales/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.total").value(120000));

        Mockito.verify(saleService).getSaleById(1L);
    }

    @Test
    @DisplayName("GET /api/sales/customer/{customerId} debe listar ventas por cliente")
    void getSalesByCustomerIdShouldReturnSales() throws Exception {
        when(saleService.getSalesByCustomer(1L)).thenReturn(List.of(buildResponse()));

        mockMvc.perform(get("/api/sales/customer/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].customerId").value(1));

        Mockito.verify(saleService).getSalesByCustomer(1L);
    }

    @Test
    @DisplayName("GET /api/sales/estado-pago/{estadoPago} debe listar ventas por estado de pago")
    void getSalesByEstadoPagoShouldReturnSales() throws Exception {
        when(saleService.getSalesByEstadoPago("APROBADO")).thenReturn(List.of(buildResponse()));

        mockMvc.perform(get("/api/sales/estado-pago/APROBADO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].estadoPago").value("APROBADO"));

        Mockito.verify(saleService).getSalesByEstadoPago("APROBADO");
    }

    private SaleRequest buildRequest() {
        SaleRequest request = new SaleRequest();
        request.setGarmentUnitId(1L);
        request.setCustomerId(1L);
        request.setCanalVenta("TIENDA_FISICA");
        request.setMetodoPago("EFECTIVO");
        request.setEstadoPago("APROBADO");
        request.setTotal(BigDecimal.valueOf(120000));
        request.setObservacion("Venta realizada en tienda física");
        return request;
    }

    private SaleResponse buildResponse() {
        SaleResponse response = new SaleResponse();
        response.setId(1L);
        response.setGarmentUnitId(1L);
        response.setCustomerId(1L);
        response.setCanalVenta("TIENDA_FISICA");
        response.setMetodoPago("EFECTIVO");
        response.setEstadoPago("APROBADO");
        response.setTotal(BigDecimal.valueOf(120000));
        response.setFechaVenta(LocalDateTime.now());
        response.setObservacion("Venta realizada en tienda física");
        return response;
    }
}