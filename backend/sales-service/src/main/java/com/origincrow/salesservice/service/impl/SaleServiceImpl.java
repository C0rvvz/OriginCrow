package com.origincrow.salesservice.service.impl;

import com.origincrow.salesservice.client.GarmentClient;
import com.origincrow.salesservice.dto.SaleRequest;
import com.origincrow.salesservice.dto.SaleResponse;
import com.origincrow.salesservice.entity.Sale;
import com.origincrow.salesservice.exception.BusinessException;
import com.origincrow.salesservice.exception.ResourceNotFoundException;
import com.origincrow.salesservice.repository.SaleRepository;
import com.origincrow.salesservice.service.interfaces.SaleService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class SaleServiceImpl implements SaleService {

    private static final String PAGO_APROBADO = "APROBADO";
    private static final Set<String> CANALES = Set.of("TIENDA_FISICA", "ONLINE");

    private final SaleRepository saleRepository;
    private final GarmentClient garmentClient;

    @Override
    public SaleResponse createSale(SaleRequest request) {

        String canal = normalize(request.getCanalVenta());
        String estadoPago = normalize(request.getEstadoPago());

        if (!CANALES.contains(canal)) {
            throw new BusinessException("Canal de venta no válido: " + canal + ". Use TIENDA_FISICA u ONLINE");
        }

        if (!PAGO_APROBADO.equals(estadoPago)) {
            throw new BusinessException("Solo se registran ventas con el pago APROBADO");
        }

        if (request.getTotal() == null || request.getTotal().signum() <= 0) {
            throw new BusinessException("El total de la venta debe ser mayor a cero");
        }

        // Marca atómica en garment-service: si la prenda no está disponible o ya se vendió,
        // aquí se detiene con el motivo y no se registra la venta.
        garmentClient.markAsSold(request.getGarmentUnitId(), canal);

        Sale sale = new Sale();

        sale.setGarmentUnitId(request.getGarmentUnitId());
        sale.setCustomerId(request.getCustomerId());
        sale.setCanalVenta(canal);
        sale.setMetodoPago(normalize(request.getMetodoPago()));
        sale.setEstadoPago(estadoPago);
        sale.setTotal(request.getTotal());
        sale.setFechaVenta(LocalDateTime.now());
        sale.setObservacion(request.getObservacion());
        sale.setVendedorId(request.getVendedorId());

        try {
            Sale savedSale = saleRepository.save(sale);
            return mapToResponse(savedSale);
        } catch (RuntimeException exception) {
            // La prenda quedó marcada como vendida pero la venta no se guardó: se libera.
            releaseGarment(request.getGarmentUnitId(), canal);
            throw exception;
        }
    }

    private void releaseGarment(Long garmentUnitId, String canal) {
        try {
            garmentClient.releaseSale(garmentUnitId, canal);
        } catch (RuntimeException releaseException) {
            log.error("No se pudo liberar la prenda {} después de un error al guardar la venta",
                    garmentUnitId, releaseException);
        }
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toUpperCase(Locale.ROOT);
    }

    @Override
    public List<SaleResponse> getAllSales() {

        return saleRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    public SaleResponse getSaleById(Long id) {

        Sale sale = saleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Venta no encontrada"));

        return mapToResponse(sale);
    }

    @Override
    public List<SaleResponse> getSalesByGarmentUnit(Long garmentUnitId) {

        return saleRepository.findByGarmentUnitId(garmentUnitId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    public List<SaleResponse> getSalesByCustomer(Long customerId) {

        return saleRepository.findByCustomerId(customerId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    public List<SaleResponse> getSalesByCanalVenta(String canalVenta) {

        return saleRepository.findByCanalVenta(canalVenta)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    public List<SaleResponse> getSalesByEstadoPago(String estadoPago) {

        return saleRepository.findByEstadoPago(estadoPago)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    private SaleResponse mapToResponse(Sale sale) {

        return new SaleResponse(
                sale.getId(),
                sale.getGarmentUnitId(),
                sale.getCustomerId(),
                sale.getCanalVenta(),
                sale.getMetodoPago(),
                sale.getEstadoPago(),
                sale.getTotal(),
                sale.getFechaVenta(),
                sale.getObservacion(),
                sale.getVendedorId()
        );
    }
}