package com.origincrow.catalogservice.service.interfaces;

import com.origincrow.catalogservice.dto.ProductRequest;
import com.origincrow.catalogservice.dto.ProductResponse;

import java.util.List;

public interface ProductService {

    ProductResponse createProduct(ProductRequest request);

    List<ProductResponse> getAllProducts();

    ProductResponse getProductById(Long id);

    List<ProductResponse> getProductsByCollection(Long collectionId);

    List<ProductResponse> getProductsByDesign(Long designId);

    List<ProductResponse> getActiveProducts();
}