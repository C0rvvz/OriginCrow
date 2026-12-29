package com.origincrow.garmentservice.controller;

import com.origincrow.garmentservice.dto.PublicStockResponse;
import com.origincrow.garmentservice.service.stock.PublicStockService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Stock público para la tienda online (sin token). */
@RestController
@RequestMapping("/api/public/stock")
@RequiredArgsConstructor
public class PublicStockController {

    private final PublicStockService publicStockService;

    @GetMapping
    public ResponseEntity<List<PublicStockResponse>> getStock() {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(publicStockService.getStock(null));
    }

    @GetMapping("/product/{productId}")
    public ResponseEntity<PublicStockResponse> getStockByProduct(@PathVariable Long productId) {
        List<PublicStockResponse> stock = publicStockService.getStock(productId);
        PublicStockResponse response = stock.isEmpty()
                ? new PublicStockResponse(productId, 0, List.of())
                : stock.get(0);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(response);
    }
}
