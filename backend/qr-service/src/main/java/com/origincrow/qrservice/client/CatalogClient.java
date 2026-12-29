package com.origincrow.qrservice.client;

import com.origincrow.qrservice.exception.ResourceNotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class CatalogClient {

    @Value("${origin.services.catalog-url:http://localhost:8082}")
    private String catalogServiceUrl;

    public ProductClientResponse getProduct(Long productId) {
        try {
            ProductClientResponse response = RestClient.create(catalogServiceUrl)
                    .get()
                    .uri("/api/products/{id}", productId)
                    .retrieve()
                    .body(ProductClientResponse.class);

            if (response == null) {
                throw new ResourceNotFoundException("Producto no encontrado");
            }

            return response;
        } catch (ResourceNotFoundException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new ResourceNotFoundException("No se pudo consultar el producto indicado", exception);
        }
    }

    public DesignClientResponse getDesign(Long designId) {
        try {
            DesignClientResponse response = RestClient.create(catalogServiceUrl)
                    .get()
                    .uri("/api/designs/{id}", designId)
                    .retrieve()
                    .body(DesignClientResponse.class);

            if (response == null) {
                throw new ResourceNotFoundException("Diseño no encontrado");
            }

            return response;
        } catch (ResourceNotFoundException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new ResourceNotFoundException("No se pudo consultar el diseño indicado", exception);
        }
    }
}