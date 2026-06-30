package com.origincrow.salesservice.service.interfaces;

import com.origincrow.salesservice.dto.SaleRequest;
import com.origincrow.salesservice.dto.SaleResponse;

import java.util.List;

public interface SaleService {

    SaleResponse createSale(SaleRequest request);

    List<SaleResponse> getAllSales();

    SaleResponse getSaleById(Long id);

    List<SaleResponse> getSalesByGarmentUnit(Long garmentUnitId);

    List<SaleResponse> getSalesByCustomer(Long customerId);

    List<SaleResponse> getSalesByCanalVenta(String canalVenta);

    List<SaleResponse> getSalesByEstadoPago(String estadoPago);
}