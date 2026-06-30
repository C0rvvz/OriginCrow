package com.origincrow.salesservice.service.impl;

import com.origincrow.salesservice.dto.SaleRequest;
import com.origincrow.salesservice.dto.SaleResponse;
import com.origincrow.salesservice.entity.Sale;
import com.origincrow.salesservice.exception.ResourceNotFoundException;
import com.origincrow.salesservice.repository.SaleRepository;
import com.origincrow.salesservice.service.interfaces.SaleService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SaleServiceImpl implements SaleService {

    private final SaleRepository saleRepository;

    @Override
    public SaleResponse createSale(SaleRequest request) {

        Sale sale = new Sale();

        sale.setGarmentUnitId(request.getGarmentUnitId());
        sale.setCustomerId(request.getCustomerId());
        sale.setCanalVenta(request.getCanalVenta());
        sale.setMetodoPago(request.getMetodoPago());
        sale.setEstadoPago(request.getEstadoPago());
        sale.setTotal(request.getTotal());
        sale.setFechaVenta(LocalDateTime.now());
        sale.setObservacion(request.getObservacion());

        Sale savedSale = saleRepository.save(sale);

        return mapToResponse(savedSale);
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
                sale.getObservacion()
        );
    }
}