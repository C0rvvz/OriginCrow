package com.origincrow.productionservice.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;

@Component
public class GarmentClient {

    @Value("${origin.services.garment-url:http://localhost:8083}")
    private String garmentServiceUrl;

    public List<GarmentUnitClientResponse> getGarmentsByCollection(Long collectionId) {
        try {
            List<GarmentUnitClientResponse> response = RestClient.create(garmentServiceUrl)
                    .get()
                    .uri("/api/garment-units/collection/{collectionId}", collectionId)
                    .retrieve()
                    .body(new ParameterizedTypeReference<List<GarmentUnitClientResponse>>() {});

            return response != null ? response : List.of();
        } catch (Exception exception) {
            return List.of();
        }
    }

    public List<GarmentUnitClientResponse> getGarmentsByProduct(Long productId) {
        try {
            List<GarmentUnitClientResponse> response = RestClient.create(garmentServiceUrl)
                    .get()
                    .uri("/api/garment-units/product/{productId}", productId)
                    .retrieve()
                    .body(new ParameterizedTypeReference<List<GarmentUnitClientResponse>>() {});

            return response != null ? response : List.of();
        } catch (Exception exception) {
            return List.of();
        }
    }

    public void createGarmentUnit(GarmentUnitClientRequest request) {
        RestClient.create(garmentServiceUrl)
                .post()
                .uri("/api/garment-units")
                .body(request)
                .retrieve()
                .toBodilessEntity();
    }
}