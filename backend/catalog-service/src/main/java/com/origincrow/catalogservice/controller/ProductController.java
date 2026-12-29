package com.origincrow.catalogservice.controller;

import com.origincrow.catalogservice.dto.ProductRequest;
import com.origincrow.catalogservice.dto.ProductResponse;
import com.origincrow.catalogservice.dto.ProductStoreUpdateRequest;
import com.origincrow.catalogservice.service.interfaces.ProductService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

    @PostMapping
    public ResponseEntity<ProductResponse> createProduct(@Valid @RequestBody ProductRequest request) {
        ProductResponse response = productService.createProduct(request);
        return ResponseEntity.ok(response);
    }

    @GetMapping
    public ResponseEntity<List<ProductResponse>> getAllProducts() {
        List<ProductResponse> response = productService.getAllProducts();
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProductResponse> getProductById(@PathVariable Long id) {
        ProductResponse response = productService.getProductById(id);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/collection/{collectionId}")
    public ResponseEntity<List<ProductResponse>> getProductsByCollection(@PathVariable Long collectionId) {
        List<ProductResponse> response = productService.getProductsByCollection(collectionId);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/design/{designId}")
    public ResponseEntity<List<ProductResponse>> getProductsByDesign(@PathVariable Long designId) {
        List<ProductResponse> response = productService.getProductsByDesign(designId);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/slug/{slug}")
    public ResponseEntity<ProductResponse> getProductBySlug(@PathVariable String slug) {
        return ResponseEntity.ok(productService.getProductBySlug(slug));
    }

    /** El administrador cambia precio, descuento, fotos o si sale en el drop. */
    @PatchMapping("/{id}")
    public ResponseEntity<ProductResponse> updateStoreData(
            @PathVariable Long id,
            @Valid @RequestBody ProductStoreUpdateRequest request
    ) {
        return ResponseEntity.ok(productService.updateStoreData(id, request));
    }

    @GetMapping("/active")
    public ResponseEntity<List<ProductResponse>> getActiveProducts() {
        List<ProductResponse> response = productService.getActiveProducts();
        return ResponseEntity.ok(response);
    }
}