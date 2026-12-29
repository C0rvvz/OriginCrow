package com.origincrow.productionservice.client;

import com.origincrow.productionservice.exception.ResourceNotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class CatalogClient {

    @Value("${origin.services.catalog-url:http://localhost:8082}")
    private String catalogServiceUrl;

    public CollectionClientResponse getCollection(Long collectionId) {
        try {
            CollectionClientResponse response = RestClient.create(catalogServiceUrl)
                    .get()
                    .uri("/api/collections/{id}", collectionId)
                    .retrieve()
                    .body(CollectionClientResponse.class);

            if (response == null) {
                throw new ResourceNotFoundException("Colección no encontrada");
            }

            return response;
        } catch (ResourceNotFoundException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new ResourceNotFoundException("No se pudo consultar la colección indicada", exception);
        }
    }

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
}