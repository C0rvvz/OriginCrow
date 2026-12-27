package com.origincrow.salesservice.controller;

import com.origincrow.salesservice.dto.SaleRequest;
import com.origincrow.salesservice.dto.SaleResponse;
import com.origincrow.salesservice.service.interfaces.SaleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/sales")
@RequiredArgsConstructor
public class SaleController {

    private final SaleService saleService;

    @PostMapping
    public ResponseEntity<SaleResponse> createSale(
            @Valid @RequestBody SaleRequest request,
            @RequestHeader(value = "X-User-Id", required = false) Long vendedorId
    ) {
        request.setVendedorId(vendedorId);

        SaleResponse response = saleService.createSale(request);
        return ResponseEntity.ok(response);
    }

    @GetMapping
    public ResponseEntity<List<SaleResponse>> getAllSales() {
        List<SaleResponse> response = saleService.getAllSales();
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<SaleResponse> getSaleById(@PathVariable Long id) {
        SaleResponse response = saleService.getSaleById(id);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/garment-unit/{garmentUnitId}")
    public ResponseEntity<List<SaleResponse>> getSalesByGarmentUnit(
            @PathVariable Long garmentUnitId
    ) {
        List<SaleResponse> response = saleService.getSalesByGarmentUnit(garmentUnitId);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/customer/{customerId}")
    public ResponseEntity<List<SaleResponse>> getSalesByCustomer(
            @PathVariable Long customerId
    ) {
        List<SaleResponse> response = saleService.getSalesByCustomer(customerId);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/canal/{canalVenta}")
    public ResponseEntity<List<SaleResponse>> getSalesByCanalVenta(
            @PathVariable String canalVenta
    ) {
        List<SaleResponse> response = saleService.getSalesByCanalVenta(canalVenta);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/estado-pago/{estadoPago}")
    public ResponseEntity<List<SaleResponse>> getSalesByEstadoPago(
            @PathVariable String estadoPago
    ) {
        List<SaleResponse> response = saleService.getSalesByEstadoPago(estadoPago);
        return ResponseEntity.ok(response);
    }
}