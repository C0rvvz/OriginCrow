package com.origincrow.reportservice.service.impl;

import com.origincrow.reportservice.dto.CustomerGarmentResponse;
import com.origincrow.reportservice.dto.CustomerGeneralReportResponse;
import com.origincrow.reportservice.dto.CustomerProfileResponse;
import com.origincrow.reportservice.dto.CustomerPurchaseResponse;
import com.origincrow.reportservice.dto.CustomerReportResponse;
import com.origincrow.reportservice.dto.GarmentStatusReportResponse;
import com.origincrow.reportservice.dto.GarmentUnitReportItem;
import com.origincrow.reportservice.dto.InventoryMovementReportItem;
import com.origincrow.reportservice.dto.ProductionStepReportItem;
import com.origincrow.reportservice.dto.QrTokenReportItem;
import com.origincrow.reportservice.dto.ReportSummaryResponse;
import com.origincrow.reportservice.dto.SaleReportItem;
import com.origincrow.reportservice.dto.SalesByChannelResponse;
import com.origincrow.reportservice.service.interfaces.ReportService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
public class ReportServiceImpl implements ReportService {

    private static final String ESTADO_PAGO_APROBADO = "APROBADO";
    private static final String ESTADO_PRENDA_APROBADA = "APROBADA";
    private static final String ESTADO_RECHAZADA = "RECHAZADA";
    private static final String ESTADO_DISPONIBLE = "DISPONIBLE";
    private static final String ESTADO_COMPLETADO = "COMPLETADO";
    private static final String SIN_CANAL = "SIN_CANAL";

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

    @Value("${GARMENT_SERVICE_URL:http://localhost:8083}")
    private String garmentServiceUrl;

    @Override
    public CustomerProfileResponse getCustomerProfile(Long customerId) {
        List<SaleReportItem> customerSales = getSales()
                .stream()
                .filter(sale -> customerId.equals(sale.getCustomerId()))
                .toList();

        List<GarmentUnitReportItem> garmentUnits = getGarmentUnits();
        List<QrTokenReportItem> qrTokens = getQrTokens();

        List<CustomerPurchaseResponse> purchases = customerSales.stream()
                .map(sale -> new CustomerPurchaseResponse(
                        sale.getId(),
                        sale.getGarmentUnitId(),
                        sale.getCanalVenta(),
                        sale.getMetodoPago(),
                        sale.getEstadoPago(),
                        sale.getTotal(),
                        sale.getFechaVenta(),
                        sale.getObservacion()
                ))
                .toList();

        List<Long> purchasedGarmentIds = customerSales.stream()
                .map(SaleReportItem::getGarmentUnitId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();

        List<CustomerGarmentResponse> linkedGarments = garmentUnits.stream()
                .filter(garment -> purchasedGarmentIds.contains(garment.getId()))
                .map(garment -> {
                    QrTokenReportItem qrToken = qrTokens.stream()
                            .filter(qr -> Objects.equals(garment.getId(), qr.getGarmentUnitId()))
                            .findFirst()
                            .orElse(null);

                    return new CustomerGarmentResponse(
                            garment.getId(),
                            garment.getProductId(),
                            garment.getCollectionId(),
                            garment.getProductionBatchId(),
                            garment.getDesignId(),
                            garment.getNumeroEdicion(),
                            garment.getTalla(),
                            garment.getColor(),
                            garment.getEstadoProduccion(),
                            garment.getEstadoComercial(),
                            garment.getUbicacionActual(),
                            qrToken == null ? null : qrToken.getToken(),
                            qrToken == null ? null : qrToken.getUrlPublica(),
                            qrToken == null ? null : qrToken.getEstado(),
                            qrToken == null ? 0 : qrToken.getCantidadEscaneos()
                    );
                })
                .toList();

        Long cantidadCompras = (long) customerSales.size();

        Long comprasAprobadas = customerSales.stream()
                .filter(sale -> ESTADO_PAGO_APROBADO.equalsIgnoreCase(sale.getEstadoPago()))
                .count();

        BigDecimal valorTotalComprado = customerSales.stream()
                .filter(sale -> ESTADO_PAGO_APROBADO.equalsIgnoreCase(sale.getEstadoPago()))
                .map(sale -> sale.getTotal() == null ? BigDecimal.ZERO : sale.getTotal())
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new CustomerProfileResponse(
                customerId,
                cantidadCompras,
                comprasAprobadas,
                valorTotalComprado,
                purchases,
                linkedGarments
        );
    }

    @Override
    public CustomerGeneralReportResponse getCustomersGeneralReport() {
        List<SaleReportItem> sales = getSales();

        List<SaleReportItem> salesWithCustomer = sales.stream()
                .filter(sale -> sale.getCustomerId() != null)
                .toList();

        Map<Long, List<SaleReportItem>> salesGroupedByCustomer = salesWithCustomer.stream()
                .collect(Collectors.groupingBy(SaleReportItem::getCustomerId));

        List<CustomerReportResponse> customerReports = salesGroupedByCustomer.entrySet()
                .stream()
                .map(entry -> {
                    Long customerId = entry.getKey();
                    List<SaleReportItem> customerSales = entry.getValue();

                    Long cantidadCompras = (long) customerSales.size();

                    Long comprasAprobadas = customerSales.stream()
                            .filter(sale -> ESTADO_PAGO_APROBADO.equalsIgnoreCase(sale.getEstadoPago()))
                            .count();

                    BigDecimal valorTotalComprado = customerSales.stream()
                            .filter(sale -> ESTADO_PAGO_APROBADO.equalsIgnoreCase(sale.getEstadoPago()))
                            .map(sale -> sale.getTotal() == null ? BigDecimal.ZERO : sale.getTotal())
                            .reduce(BigDecimal.ZERO, BigDecimal::add);

                    return new CustomerReportResponse(
                            customerId,
                            cantidadCompras,
                            comprasAprobadas,
                            valorTotalComprado
                    );
                })
                .sorted(Comparator.comparing(CustomerReportResponse::customerId))
                .toList();

        Long totalClientesConCompras = (long) customerReports.size();

        Long totalComprasRegistradas = (long) salesWithCustomer.size();

        Long comprasAprobadas = salesWithCustomer.stream()
                .filter(sale -> ESTADO_PAGO_APROBADO.equalsIgnoreCase(sale.getEstadoPago()))
                .count();

        BigDecimal valorTotalComprasAprobadas = salesWithCustomer.stream()
                .filter(sale -> ESTADO_PAGO_APROBADO.equalsIgnoreCase(sale.getEstadoPago()))
                .map(sale -> sale.getTotal() == null ? BigDecimal.ZERO : sale.getTotal())
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new CustomerGeneralReportResponse(
                totalClientesConCompras,
                totalComprasRegistradas,
                comprasAprobadas,
                valorTotalComprasAprobadas,
                customerReports
        );
    }

    @Override
    public List<GarmentStatusReportResponse> getGarmentsByProductionStatus() {
        List<GarmentUnitReportItem> garmentUnits = getGarmentUnits();

        Map<String, Long> garmentsByStatus = garmentUnits.stream()
                .filter(garment -> garment.getEstadoProduccion() != null)
                .filter(garment ->
                        ESTADO_PRENDA_APROBADA.equalsIgnoreCase(garment.getEstadoProduccion())
                                || ESTADO_RECHAZADA.equalsIgnoreCase(garment.getEstadoProduccion())
                )
                .collect(Collectors.groupingBy(
                        garment -> garment.getEstadoProduccion().toUpperCase(),
                        Collectors.counting()
                ));

        return garmentsByStatus.entrySet()
                .stream()
                .map(entry -> new GarmentStatusReportResponse(
                        entry.getKey(),
                        entry.getValue()
                ))
                .sorted(Comparator.comparing(GarmentStatusReportResponse::estadoProduccion))
                .toList();
    }

    @Override
    public ReportSummaryResponse getSummary() {
        List<SaleReportItem> sales = getSales();
        List<InventoryMovementReportItem> inventoryMovements = getInventoryMovements();
        List<ProductionStepReportItem> productionSteps = getProductionSteps();
        List<QrTokenReportItem> qrTokens = getQrTokens();

        Long totalVentas = (long) sales.size();

        BigDecimal valorTotalVentas = sales.stream()
                .map(sale -> sale.getTotal() == null ? BigDecimal.ZERO : sale.getTotal())
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Long prendasVendidas = sales.stream()
                .filter(sale -> ESTADO_PAGO_APROBADO.equalsIgnoreCase(sale.getEstadoPago()))
                .count();

        Long prendasDisponibles = inventoryMovements.stream()
                .filter(movement -> ESTADO_DISPONIBLE.equalsIgnoreCase(movement.getEstadoInventario()))
                .count();

        Long prendasEnProduccion = productionSteps.stream()
                .filter(step -> !ESTADO_COMPLETADO.equalsIgnoreCase(step.getEstado()))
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

    @Override
    public List<SalesByChannelResponse> getSalesByChannel() {
        List<SaleReportItem> sales = getSales();

        Map<String, List<SaleReportItem>> salesGroupedByChannel = sales.stream()
                .collect(Collectors.groupingBy(this::resolveCanalVenta));

        return salesGroupedByChannel.entrySet()
                .stream()
                .map(entry -> {
                    String canalVenta = entry.getKey();
                    List<SaleReportItem> salesByChannel = entry.getValue();

                    Long cantidadVentas = (long) salesByChannel.size();

                    Long ventasAprobadas = salesByChannel.stream()
                            .filter(sale -> ESTADO_PAGO_APROBADO.equalsIgnoreCase(sale.getEstadoPago()))
                            .count();

                    BigDecimal valorTotal = salesByChannel.stream()
                            .filter(sale -> ESTADO_PAGO_APROBADO.equalsIgnoreCase(sale.getEstadoPago()))
                            .map(sale -> sale.getTotal() == null ? BigDecimal.ZERO : sale.getTotal())
                            .reduce(BigDecimal.ZERO, BigDecimal::add);

                    return new SalesByChannelResponse(
                            canalVenta,
                            cantidadVentas,
                            ventasAprobadas,
                            valorTotal
                    );
                })
                .sorted(Comparator.comparing(SalesByChannelResponse::canalVenta))
                .toList();
    }

    private String resolveCanalVenta(SaleReportItem sale) {
        if (sale.getCanalVenta() == null || sale.getCanalVenta().isBlank()) {
            return SIN_CANAL;
        }

        return sale.getCanalVenta();
    }

    private List<GarmentUnitReportItem> getGarmentUnits() {
        try {
            GarmentUnitReportItem[] response = restClient.get()
                    .uri(garmentServiceUrl + "/api/garment-units")
                    .retrieve()
                    .body(GarmentUnitReportItem[].class);

            return response == null ? List.of() : Arrays.asList(response);

        } catch (RestClientException exception) {
            return List.of();
        }
    }

    private List<SaleReportItem> getSales() {
        try {
            SaleReportItem[] response = restClient.get()
                    .uri(salesServiceUrl + "/api/sales")
                    .retrieve()
                    .body(SaleReportItem[].class);

            return response == null ? List.of() : Arrays.asList(response);

        } catch (RestClientException exception) {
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

        } catch (RestClientException exception) {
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

        } catch (RestClientException exception) {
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

        } catch (RestClientException exception) {
            return List.of();
        }
    }
}