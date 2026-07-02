package com.origincrow.reportservice.service.impl;

import com.origincrow.reportservice.dto.ReportSummaryResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class ReportServiceImplTest {

    private MockRestServiceServer server;
    private ReportServiceImpl reportService;

    @BeforeEach
    void setUp() {
        RestClient.Builder restClientBuilder = RestClient.builder();

        server = MockRestServiceServer.bindTo(restClientBuilder).build();

        reportService = new ReportServiceImpl(restClientBuilder);

        ReflectionTestUtils.setField(reportService, "salesServiceUrl", "http://sales-service-test");
        ReflectionTestUtils.setField(reportService, "inventoryServiceUrl", "http://inventory-service-test");
        ReflectionTestUtils.setField(reportService, "productionServiceUrl", "http://production-service-test");
        ReflectionTestUtils.setField(reportService, "qrServiceUrl", "http://qr-service-test");
    }

    @Test
    @DisplayName("Debe calcular correctamente el resumen administrativo con datos de microservicios")
    void getSummaryShouldCalculateAdministrativeSummary() {
        String salesJson = """
                [
                  {
                    "id": 1,
                    "garmentUnitId": 1,
                    "customerId": 1,
                    "canalVenta": "TIENDA_FISICA",
                    "metodoPago": "EFECTIVO",
                    "estadoPago": "APROBADO",
                    "total": 120000
                  },
                  {
                    "id": 2,
                    "garmentUnitId": 2,
                    "customerId": 2,
                    "canalVenta": "ONLINE",
                    "metodoPago": "TARJETA",
                    "estadoPago": "RECHAZADO",
                    "total": 80000
                  }
                ]
                """;

        String inventoryJson = """
                [
                  {
                    "id": 1,
                    "garmentUnitId": 1,
                    "tipoMovimiento": "TRASLADO",
                    "ubicacionDestino": "TIENDA_FISICA",
                    "estadoInventario": "DISPONIBLE"
                  },
                  {
                    "id": 2,
                    "garmentUnitId": 2,
                    "tipoMovimiento": "VENTA",
                    "ubicacionDestino": "CLIENTE",
                    "estadoInventario": "VENDIDA"
                  }
                ]
                """;

        String productionJson = """
                [
                  {
                    "id": 1,
                    "garmentUnitId": 1,
                    "nombrePaso": "ESTAMPADO",
                    "estado": "COMPLETADO"
                  },
                  {
                    "id": 2,
                    "garmentUnitId": 2,
                    "nombrePaso": "CONFECCION",
                    "estado": "EN_PROCESO"
                  },
                  {
                    "id": 3,
                    "garmentUnitId": 2,
                    "nombrePaso": "CONTROL_CALIDAD",
                    "estado": "PENDIENTE"
                  }
                ]
                """;

        String qrJson = """
                [
                  {
                    "id": 1,
                    "garmentUnitId": 1,
                    "token": "OC-2026-0001-B04D",
                    "cantidadEscaneos": 3
                  },
                  {
                    "id": 2,
                    "garmentUnitId": 2,
                    "token": "OC-2026-0002-A91C",
                    "cantidadEscaneos": 5
                  }
                ]
                """;

        server.expect(requestTo("http://sales-service-test/api/sales"))
                .andRespond(withSuccess(salesJson, MediaType.APPLICATION_JSON));

        server.expect(requestTo("http://inventory-service-test/api/inventory-movements"))
                .andRespond(withSuccess(inventoryJson, MediaType.APPLICATION_JSON));

        server.expect(requestTo("http://production-service-test/api/production-steps"))
                .andRespond(withSuccess(productionJson, MediaType.APPLICATION_JSON));

        server.expect(requestTo("http://qr-service-test/api/qr-tokens"))
                .andRespond(withSuccess(qrJson, MediaType.APPLICATION_JSON));

        ReportSummaryResponse summary = reportService.getSummary();

        assertThat(summary.getTotalVentas()).isEqualTo(2L);
        assertThat(summary.getValorTotalVentas()).isEqualByComparingTo(BigDecimal.valueOf(200000));
        assertThat(summary.getPrendasVendidas()).isEqualTo(1L);
        assertThat(summary.getPrendasDisponibles()).isEqualTo(1L);
        assertThat(summary.getPrendasEnProduccion()).isEqualTo(1L);
        assertThat(summary.getQrEscaneados()).isEqualTo(8L);
        assertThat(summary.getMensaje()).isEqualTo("Resumen administrativo calculado con datos reales de los microservicios");

        server.verify();
    }

    @Test
    @DisplayName("Debe retornar resumen en cero cuando los microservicios no responden")
    void getSummaryShouldReturnZerosWhenExternalServicesFail() {
        server.expect(requestTo("http://sales-service-test/api/sales"))
                .andRespond(withServerError());

        server.expect(requestTo("http://inventory-service-test/api/inventory-movements"))
                .andRespond(withServerError());

        server.expect(requestTo("http://production-service-test/api/production-steps"))
                .andRespond(withServerError());

        server.expect(requestTo("http://qr-service-test/api/qr-tokens"))
                .andRespond(withServerError());

        ReportSummaryResponse summary = reportService.getSummary();

        assertThat(summary.getTotalVentas()).isEqualTo(0L);
        assertThat(summary.getValorTotalVentas()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(summary.getPrendasVendidas()).isEqualTo(0L);
        assertThat(summary.getPrendasDisponibles()).isEqualTo(0L);
        assertThat(summary.getPrendasEnProduccion()).isEqualTo(0L);
        assertThat(summary.getQrEscaneados()).isEqualTo(0L);

        server.verify();
    }
}