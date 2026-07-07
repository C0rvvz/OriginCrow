package com.origincrow.reportservice.controller;

import com.origincrow.reportservice.dto.*;
import com.origincrow.reportservice.security.ReportJwtService;
import com.origincrow.reportservice.service.interfaces.ReportService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ReportController.class)
@AutoConfigureMockMvc(addFilters = false)
class ReportControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ReportService reportService;

    @MockitoBean
    private ReportJwtService reportJwtService;

    @Test
    void debeConsultarResumenAdministrativo() throws Exception {
        ReportSummaryResponse response = new ReportSummaryResponse(
                2L,
                BigDecimal.valueOf(240000),
                2L,
                1L,
                1L,
                3L,
                "Resumen administrativo calculado con datos reales de los microservicios"
        );

        when(reportService.getSummary()).thenReturn(response);

        mockMvc.perform(get("/api/reports/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalVentas").value(2))
                .andExpect(jsonPath("$.valorTotalVentas").value(240000))
                .andExpect(jsonPath("$.prendasVendidas").value(2))
                .andExpect(jsonPath("$.prendasDisponibles").value(1))
                .andExpect(jsonPath("$.prendasEnProduccion").value(1))
                .andExpect(jsonPath("$.qrEscaneados").value(3));
    }

    @Test
    void debeConsultarVentasPorCanal() throws Exception {
        when(reportService.getSalesByChannel()).thenReturn(List.of(
                new SalesByChannelResponse(
                        "TIENDA_FISICA",
                        3L,
                        2L,
                        BigDecimal.valueOf(240000)
                )
        ));

        mockMvc.perform(get("/api/reports/sales-by-channel"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].canalVenta").value("TIENDA_FISICA"))
                .andExpect(jsonPath("$[0].cantidadVentas").value(3))
                .andExpect(jsonPath("$[0].ventasAprobadas").value(2))
                .andExpect(jsonPath("$[0].valorTotal").value(240000));
    }

    @Test
    void debeConsultarPrendasPorEstadoProduccion() throws Exception {
        when(reportService.getGarmentsByProductionStatus()).thenReturn(List.of(
                new GarmentStatusReportResponse("APROBADA", 4L),
                new GarmentStatusReportResponse("RECHAZADA", 1L)
        ));

        mockMvc.perform(get("/api/reports/garments-by-production-status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].estadoProduccion").value("APROBADA"))
                .andExpect(jsonPath("$[0].cantidadPrendas").value(4))
                .andExpect(jsonPath("$[1].estadoProduccion").value("RECHAZADA"))
                .andExpect(jsonPath("$[1].cantidadPrendas").value(1));
    }

    @Test
    void debeConsultarReporteGeneralDeClientes() throws Exception {
        CustomerGeneralReportResponse response = new CustomerGeneralReportResponse(
                1L,
                2L,
                2L,
                BigDecimal.valueOf(240000),
                List.of(
                        new CustomerReportResponse(
                                1L,
                                2L,
                                2L,
                                BigDecimal.valueOf(240000)
                        )
                )
        );

        when(reportService.getCustomersGeneralReport()).thenReturn(response);

        mockMvc.perform(get("/api/reports/customers-general"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalClientesConCompras").value(1))
                .andExpect(jsonPath("$.totalComprasRegistradas").value(2))
                .andExpect(jsonPath("$.comprasAprobadas").value(2))
                .andExpect(jsonPath("$.valorTotalComprasAprobadas").value(240000))
                .andExpect(jsonPath("$.clientes[0].customerId").value(1));
    }

    @Test
    void debeConsultarPerfilDeCliente() throws Exception {
        CustomerProfileResponse response = new CustomerProfileResponse(
                1L,
                1L,
                1L,
                BigDecimal.valueOf(120000),
                List.of(),
                List.of()
        );

        when(reportService.getCustomerProfile(1L)).thenReturn(response);

        mockMvc.perform(get("/api/reports/customer-profile/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customerId").value(1))
                .andExpect(jsonPath("$.cantidadCompras").value(1))
                .andExpect(jsonPath("$.comprasAprobadas").value(1))
                .andExpect(jsonPath("$.valorTotalComprado").value(120000));
    }
}