package com.origincrow.reportservice.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.origincrow.reportservice.dto.CustomerGeneralReportResponse;
import com.origincrow.reportservice.dto.CustomerProfileResponse;
import com.origincrow.reportservice.dto.GarmentStatusReportResponse;
import com.origincrow.reportservice.dto.ReportSummaryResponse;
import com.origincrow.reportservice.dto.SalesByChannelResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class ReportServiceImplTest {

    private static final String SALES_URL = "http://sales-service";
    private static final String INVENTORY_URL = "http://inventory-service";
    private static final String PRODUCTION_URL = "http://production-service";
    private static final String QR_URL = "http://qr-service";
    private static final String GARMENT_URL = "http://garment-service";

    private MockRestServiceServer mockServer;
    private ReportServiceImpl reportService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        RestClient.Builder restClientBuilder = RestClient.builder();

        mockServer = MockRestServiceServer
                .bindTo(restClientBuilder)
                .ignoreExpectOrder(true)
                .build();

        reportService = new ReportServiceImpl(restClientBuilder);

        ReflectionTestUtils.setField(reportService, "salesServiceUrl", SALES_URL);
        ReflectionTestUtils.setField(reportService, "inventoryServiceUrl", INVENTORY_URL);
        ReflectionTestUtils.setField(reportService, "productionServiceUrl", PRODUCTION_URL);
        ReflectionTestUtils.setField(reportService, "qrServiceUrl", QR_URL);
        ReflectionTestUtils.setField(reportService, "garmentServiceUrl", GARMENT_URL);
    }

    @Test
    void debeCalcularResumenAdministrativoConDatosDeMicroservicios() {
        mockSales("""
                [
                  {
                    "id": 1,
                    "garmentUnitId": 10,
                    "customerId": 1,
                    "canalVenta": "TIENDA_FISICA",
                    "metodoPago": "EFECTIVO",
                    "estadoPago": "APROBADO",
                    "total": 120000,
                    "observacion": "Venta aprobada"
                  },
                  {
                    "id": 2,
                    "garmentUnitId": 11,
                    "customerId": 1,
                    "canalVenta": "ONLINE",
                    "metodoPago": "TARJETA",
                    "estadoPago": "RECHAZADO",
                    "total": null,
                    "observacion": "Venta rechazada"
                  }
                ]
                """);

        mockInventory("""
                [
                  {
                    "id": 1,
                    "garmentUnitId": 10,
                    "tipoMovimiento": "TRASLADO",
                    "estadoInventario": "DISPONIBLE"
                  },
                  {
                    "id": 2,
                    "garmentUnitId": 11,
                    "tipoMovimiento": "SALIDA",
                    "estadoInventario": "VENDIDA"
                  }
                ]
                """);

        mockProduction("""
                [
                  {
                    "id": 1,
                    "garmentUnitId": 10,
                    "nombrePaso": "ESTAMPADO",
                    "estado": "PENDIENTE"
                  },
                  {
                    "id": 2,
                    "garmentUnitId": 10,
                    "nombrePaso": "CALIDAD",
                    "estado": "EN_PROCESO"
                  },
                  {
                    "id": 3,
                    "garmentUnitId": 11,
                    "nombrePaso": "EMPAQUE",
                    "estado": "COMPLETADO"
                  }
                ]
                """);

        mockQr("""
                [
                  {
                    "id": 1,
                    "garmentUnitId": 10,
                    "token": "OC-2026-0010-AAAA",
                    "estado": "ACTIVO",
                    "cantidadEscaneos": 3
                  },
                  {
                    "id": 2,
                    "garmentUnitId": 11,
                    "token": "OC-2026-0011-BBBB",
                    "estado": "ACTIVO",
                    "cantidadEscaneos": null
                  }
                ]
                """);

        ReportSummaryResponse response = reportService.getSummary();
        Map<String, Object> result = toMap(response);

        assertThat(result.get("totalVentas")).isEqualTo(2L);
        assertThat(asBigDecimal(result.get("valorTotalVentas"))).isEqualByComparingTo("120000");
        assertThat(result.get("prendasVendidas")).isEqualTo(1L);
        assertThat(result.get("prendasDisponibles")).isEqualTo(1L);
        assertThat(result.get("prendasEnProduccion")).isEqualTo(1L);
        assertThat(result.get("qrEscaneados")).isEqualTo(3L);
        assertThat(result.get("mensaje").toString()).contains("Resumen administrativo");

        mockServer.verify();
    }

    @Test
    void debeAgruparVentasPorCanal() {
        mockSales("""
                [
                  {
                    "id": 1,
                    "garmentUnitId": 10,
                    "customerId": 1,
                    "canalVenta": "TIENDA_FISICA",
                    "estadoPago": "APROBADO",
                    "total": 120000
                  },
                  {
                    "id": 2,
                    "garmentUnitId": 11,
                    "customerId": 1,
                    "canalVenta": "TIENDA_FISICA",
                    "estadoPago": "RECHAZADO",
                    "total": 50000
                  },
                  {
                    "id": 3,
                    "garmentUnitId": 12,
                    "customerId": 2,
                    "canalVenta": null,
                    "estadoPago": "APROBADO",
                    "total": 60000
                  },
                  {
                    "id": 4,
                    "garmentUnitId": 13,
                    "customerId": 2,
                    "canalVenta": "",
                    "estadoPago": "APROBADO",
                    "total": 40000
                  }
                ]
                """);

        List<SalesByChannelResponse> response = reportService.getSalesByChannel();

        assertThat(response).hasSize(2);

        Map<String, Object> sinCanal = toMap(response.get(0));
        Map<String, Object> tiendaFisica = toMap(response.get(1));

        assertThat(sinCanal.get("canalVenta")).isEqualTo("SIN_CANAL");
        assertThat(sinCanal.get("cantidadVentas")).isEqualTo(2L);
        assertThat(sinCanal.get("ventasAprobadas")).isEqualTo(2L);
        assertThat(asBigDecimal(sinCanal.get("valorTotal"))).isEqualByComparingTo("100000");

        assertThat(tiendaFisica.get("canalVenta")).isEqualTo("TIENDA_FISICA");
        assertThat(tiendaFisica.get("cantidadVentas")).isEqualTo(2L);
        assertThat(tiendaFisica.get("ventasAprobadas")).isEqualTo(1L);
        assertThat(asBigDecimal(tiendaFisica.get("valorTotal"))).isEqualByComparingTo("120000");

        mockServer.verify();
    }

    @Test
    void debeConsultarPrendasAprobadasYRechazadas() {
        mockGarments("""
                [
                  {
                    "id": 1,
                    "productId": 1,
                    "collectionId": 1,
                    "designId": 1,
                    "numeroEdicion": 1,
                    "estadoProduccion": "APROBADA"
                  },
                  {
                    "id": 2,
                    "productId": 1,
                    "collectionId": 1,
                    "designId": 1,
                    "numeroEdicion": 2,
                    "estadoProduccion": "RECHAZADA"
                  },
                  {
                    "id": 3,
                    "productId": 1,
                    "collectionId": 1,
                    "designId": 1,
                    "numeroEdicion": 3,
                    "estadoProduccion": "CREADA"
                  },
                  {
                    "id": 4,
                    "productId": 1,
                    "collectionId": 1,
                    "designId": 1,
                    "numeroEdicion": 4,
                    "estadoProduccion": null
                  }
                ]
                """);

        List<GarmentStatusReportResponse> response = reportService.getGarmentsByProductionStatus();

        assertThat(response).hasSize(2);

        Map<String, Object> aprobada = toMap(response.get(0));
        Map<String, Object> rechazada = toMap(response.get(1));

        assertThat(aprobada.get("estadoProduccion")).isEqualTo("APROBADA");
        assertThat(aprobada.get("cantidadPrendas")).isEqualTo(1L);

        assertThat(rechazada.get("estadoProduccion")).isEqualTo("RECHAZADA");
        assertThat(rechazada.get("cantidadPrendas")).isEqualTo(1L);

        mockServer.verify();
    }

    @Test
    void debeCalcularReporteGeneralDeClientes() {
        mockSales("""
                [
                  {
                    "id": 1,
                    "garmentUnitId": 10,
                    "customerId": 1,
                    "canalVenta": "TIENDA_FISICA",
                    "estadoPago": "APROBADO",
                    "total": 120000
                  },
                  {
                    "id": 2,
                    "garmentUnitId": 11,
                    "customerId": 1,
                    "canalVenta": "ONLINE",
                    "estadoPago": "PENDIENTE",
                    "total": 50000
                  },
                  {
                    "id": 3,
                    "garmentUnitId": 12,
                    "customerId": 2,
                    "canalVenta": "ONLINE",
                    "estadoPago": "APROBADO",
                    "total": 80000
                  },
                  {
                    "id": 4,
                    "garmentUnitId": 13,
                    "customerId": null,
                    "canalVenta": "ONLINE",
                    "estadoPago": "APROBADO",
                    "total": 999999
                  }
                ]
                """);

        CustomerGeneralReportResponse response = reportService.getCustomersGeneralReport();
        Map<String, Object> result = toMap(response);

        assertThat(result.get("totalClientesConCompras")).isEqualTo(2L);
        assertThat(result.get("totalComprasRegistradas")).isEqualTo(3L);
        assertThat(result.get("comprasAprobadas")).isEqualTo(2L);
        assertThat(asBigDecimal(result.get("valorTotalComprasAprobadas"))).isEqualByComparingTo("200000");

        List<?> clientes = (List<?>) result.get("clientes");
        assertThat(clientes).hasSize(2);

        mockServer.verify();
    }

    @Test
    void debeConsultarPerfilDeClienteConComprasYPrendasVinculadas() {
        mockSales("""
                [
                  {
                    "id": 1,
                    "garmentUnitId": 10,
                    "customerId": 1,
                    "canalVenta": "TIENDA_FISICA",
                    "metodoPago": "EFECTIVO",
                    "estadoPago": "APROBADO",
                    "total": 120000,
                    "observacion": "Primera compra"
                  },
                  {
                    "id": 2,
                    "garmentUnitId": 11,
                    "customerId": 1,
                    "canalVenta": "ONLINE",
                    "metodoPago": "TARJETA",
                    "estadoPago": "PENDIENTE",
                    "total": 50000,
                    "observacion": "Segunda compra"
                  },
                  {
                    "id": 3,
                    "garmentUnitId": 99,
                    "customerId": 2,
                    "canalVenta": "ONLINE",
                    "metodoPago": "TARJETA",
                    "estadoPago": "APROBADO",
                    "total": 90000,
                    "observacion": "Compra otro cliente"
                  }
                ]
                """);

        mockGarments("""
                [
                  {
                    "id": 10,
                    "productId": 1,
                    "collectionId": 2,
                    "productionBatchId": 3,
                    "designId": 4,
                    "numeroEdicion": 1,
                    "talla": "M",
                    "color": "Negro",
                    "estadoProduccion": "APROBADA",
                    "estadoComercial": "DISPONIBLE",
                    "ubicacionActual": "TIENDA_FISICA"
                  },
                  {
                    "id": 11,
                    "productId": 1,
                    "collectionId": 2,
                    "productionBatchId": 3,
                    "designId": 4,
                    "numeroEdicion": 2,
                    "talla": "L",
                    "color": "Negro",
                    "estadoProduccion": "CREADA",
                    "estadoComercial": "NO_DISPONIBLE",
                    "ubicacionActual": "BODEGA"
                  }
                ]
                """);

        mockQr("""
                [
                  {
                    "id": 1,
                    "garmentUnitId": 10,
                    "token": "OC-2026-0010-AAAA",
                    "urlPublica": "http://localhost:8080/api/public/qr/OC-2026-0010-AAAA",
                    "estado": "ACTIVO",
                    "cantidadEscaneos": 5
                  }
                ]
                """);

        CustomerProfileResponse response = reportService.getCustomerProfile(1L);
        Map<String, Object> result = toMap(response);

        assertThat(result.get("customerId")).isEqualTo(1L);
        assertThat(result.get("cantidadCompras")).isEqualTo(2L);
        assertThat(result.get("comprasAprobadas")).isEqualTo(1L);
        assertThat(asBigDecimal(result.get("valorTotalComprado"))).isEqualByComparingTo("120000");

        mockServer.verify();
    }

    @Test
    void debeRetornarValoresEnCeroCuandoLosMicroserviciosFallan() {
        mockServer.expect(requestTo(SALES_URL + "/api/sales"))
                .andRespond(withServerError());

        mockServer.expect(requestTo(INVENTORY_URL + "/api/inventory-movements"))
                .andRespond(withServerError());

        mockServer.expect(requestTo(PRODUCTION_URL + "/api/production-steps"))
                .andRespond(withServerError());

        mockServer.expect(requestTo(QR_URL + "/api/qr-tokens"))
                .andRespond(withServerError());

        ReportSummaryResponse response = reportService.getSummary();
        Map<String, Object> result = toMap(response);

        assertThat(result.get("totalVentas")).isEqualTo(0L);
        assertThat(asBigDecimal(result.get("valorTotalVentas"))).isEqualByComparingTo("0");
        assertThat(result.get("prendasVendidas")).isEqualTo(0L);
        assertThat(result.get("prendasDisponibles")).isEqualTo(0L);
        assertThat(result.get("prendasEnProduccion")).isEqualTo(0L);
        assertThat(result.get("qrEscaneados")).isEqualTo(0L);

        mockServer.verify();
    }

    private void mockSales(String json) {
        mockServer.expect(requestTo(SALES_URL + "/api/sales"))
                .andRespond(withSuccess(json, MediaType.APPLICATION_JSON));
    }

    private void mockInventory(String json) {
        mockServer.expect(requestTo(INVENTORY_URL + "/api/inventory-movements"))
                .andRespond(withSuccess(json, MediaType.APPLICATION_JSON));
    }

    private void mockProduction(String json) {
        mockServer.expect(requestTo(PRODUCTION_URL + "/api/production-steps"))
                .andRespond(withSuccess(json, MediaType.APPLICATION_JSON));
    }

    private void mockQr(String json) {
        mockServer.expect(requestTo(QR_URL + "/api/qr-tokens"))
                .andRespond(withSuccess(json, MediaType.APPLICATION_JSON));
    }

    private void mockGarments(String json) {
        mockServer.expect(requestTo(GARMENT_URL + "/api/garment-units"))
                .andRespond(withSuccess(json, MediaType.APPLICATION_JSON));
    }

    private Map<String, Object> toMap(Object value) {
        return objectMapper.convertValue(value, new TypeReference<>() {
        });
    }

    private BigDecimal asBigDecimal(Object value) {
        if (value == null) {
            return BigDecimal.ZERO;
        }

        return new BigDecimal(value.toString());
    }
}