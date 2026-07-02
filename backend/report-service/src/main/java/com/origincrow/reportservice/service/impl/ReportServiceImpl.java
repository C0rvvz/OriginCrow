package com.origincrow.reportservice.service.impl;

import com.origincrow.reportservice.dto.InventoryMovementReportItem;
import com.origincrow.reportservice.dto.ProductionStepReportItem;
import com.origincrow.reportservice.dto.QrTokenReportItem;
import com.origincrow.reportservice.dto.ReportSummaryResponse;
import com.origincrow.reportservice.dto.SaleReportItem;
import com.origincrow.reportservice.service.interfaces.ReportService;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.beans.factory.annotation.Value;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

@Service
public class ReportServiceImpl implements ReportService {

    private final RestClient restClient;

    public ReportServiceImpl(RestClient.Builder restClientBuilder) {
        this.restClient = restClientBuilder.build();
    }

    @Value("${SALES_SERVICE_URL:http://localhost:8087}")
    private String salesServiceUrl;

    @Value("${INVENTORY_SERVICE_URL:http://localhost:8086}")
    private String inventoryServiceUrl;

    @Value("${PRODUCTION_SERVICE_URL:http://localhost:8085}")
    private String productionServiceUrl;

    @Value("${QR_SERVICE_URL:http://localhost:8084}")
    private String qrServiceUrl;

    @Override
    public ReportSummaryResponse getSummary() {

        List<SaleReportItem> sales = getSales();
        List<InventoryMovementReportItem> inventoryMovements = getInventoryMovements();
        List<ProductionStepReportItem> productionSteps = getProductionSteps();
        List<QrTokenReportItem> qrTokens = getQrTokens();

        Long totalVentas = (long) sales.size();

        BigDecimal valorTotalVentas = sales.stream()
                .map(SaleReportItem::getTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Long prendasVendidas = sales.stream()
                .filter(sale -> "APROBADO".equalsIgnoreCase(sale.getEstadoPago()))
                .count();

        Long prendasDisponibles = inventoryMovements.stream()
                .filter(movement -> "DISPONIBLE".equalsIgnoreCase(movement.getEstadoInventario()))
                .count();

        Long prendasEnProduccion = productionSteps.stream()
                .filter(step -> !"COMPLETADO".equalsIgnoreCase(step.getEstado()))
                .map(ProductionStepReportItem::getGarmentUnitId)
                .distinct()
                .count();

        Long qrEscaneados = qrTokens.stream()
                .mapToLong(qr -> qr.getCantidadEscaneos() == null ? 0 : qr.getCantidadEscaneos())
                .sum();

        return new ReportSummaryResponse(
                totalVentas,
                valorTotalVentas,
                prendasVendidas,
                prendasDisponibles,
                prendasEnProduccion,
                qrEscaneados,
                "Resumen administrativo calculado con datos reales de los microservicios"
        );
    }

    private List<SaleReportItem> getSales() {
        try {
            SaleReportItem[] response = restClient.get()
                    .uri(salesServiceUrl + "/api/sales")
                    .retrieve()
                    .body(SaleReportItem[].class);

            return response == null ? List.of() : Arrays.asList(response);

        } catch (RestClientException e) {
            return List.of();
        }
    }

    private List<InventoryMovementReportItem> getInventoryMovements() {
        try {
            InventoryMovementReportItem[] response = restClient.get()
                    .uri(inventoryServiceUrl + "/api/inventory-movements")
                    .retrieve()
                    .body(InventoryMovementReportItem[].class);

            return response == null ? List.of() : Arrays.asList(response);

        } catch (RestClientException e) {
            return List.of();
        }
    }

    private List<ProductionStepReportItem> getProductionSteps() {
        try {
            ProductionStepReportItem[] response = restClient.get()
                    .uri(productionServiceUrl + "/api/production-steps")
                    .retrieve()
                    .body(ProductionStepReportItem[].class);

            return response == null ? List.of() : Arrays.asList(response);

        } catch (RestClientException e) {
            return List.of();
        }
    }

    private List<QrTokenReportItem> getQrTokens() {
        try {
            QrTokenReportItem[] response = restClient.get()
                    .uri(qrServiceUrl + "/api/qr-tokens")
                    .retrieve()
                    .body(QrTokenReportItem[].class);

            return response == null ? List.of() : Arrays.asList(response);

        } catch (RestClientException e) {
            return List.of();
        }
    }
}