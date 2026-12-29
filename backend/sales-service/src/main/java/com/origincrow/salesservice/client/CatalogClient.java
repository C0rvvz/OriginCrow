package com.origincrow.salesservice.client;

import com.origincrow.salesservice.exception.ResourceNotFoundException;
import com.origincrow.salesservice.exception.ServiceUnavailableException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

/**
 * Consulta el catálogo para saber el precio real de cada prenda de un pedido.
 * El precio nunca se toma de lo que envía el cliente.
 */
@Component
public class CatalogClient {

    private static final String SERVICIO_NO_DISPONIBLE = "No se pudo comunicar con el catálogo";

    private final RestClient restClient;

    public CatalogClient(@Value("${origin.services.catalog-url:http://localhost:8082}") String catalogServiceUrl) {
        this.restClient = RestClient.create(catalogServiceUrl);
    }

    public ProductInfo getProduct(Long productId) {
        try {
            ProductInfo product = restClient.get()
                    .uri("/api/products/{id}", productId)
                    .retrieve()
                    .body(ProductInfo.class);

            if (product == null) {
                throw new ResourceNotFoundException("Producto no encontrado");
            }

            return product;
        } catch (RestClientResponseException exception) {
            if (exception.getStatusCode().value() == HttpStatus.NOT_FOUND.value()) {
                throw new ResourceNotFoundException("Producto no encontrado", exception);
            }
            throw new ServiceUnavailableException(SERVICIO_NO_DISPONIBLE, exception);
        } catch (RestClientException exception) {
            throw new ServiceUnavailableException(SERVICIO_NO_DISPONIBLE, exception);
        }
    }
}
