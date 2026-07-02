package com.origincrow.reportservice.controller;

import com.origincrow.reportservice.dto.ReportSummaryResponse;
import com.origincrow.reportservice.service.interfaces.ReportService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ReportController.class)
class ReportControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ReportService reportService;

    @Test
    @DisplayName("GET /api/reports/summary debe retornar resumen administrativo")
    void getSummaryShouldReturnAdministrativeSummary() throws Exception {
        ReportSummaryResponse response = new ReportSummaryResponse(
                1L,
                BigDecimal.valueOf(120000),
                1L,
                1L,
                0L,
                3L,
                "Resumen administrativo calculado con datos reales de los microservicios"
        );

        when(reportService.getSummary()).thenReturn(response);

        mockMvc.perform(get("/api/reports/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalVentas").value(1))
                .andExpect(jsonPath("$.valorTotalVentas").value(120000))
                .andExpect(jsonPath("$.prendasVendidas").value(1))
                .andExpect(jsonPath("$.prendasDisponibles").value(1))
                .andExpect(jsonPath("$.prendasEnProduccion").value(0))
                .andExpect(jsonPath("$.qrEscaneados").value(3))
                .andExpect(jsonPath("$.mensaje").value("Resumen administrativo calculado con datos reales de los microservicios"));

        Mockito.verify(reportService).getSummary();
    }
}