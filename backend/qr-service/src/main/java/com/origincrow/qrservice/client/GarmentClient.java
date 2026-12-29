package com.origincrow.qrservice.client;

import com.origincrow.qrservice.exception.ResourceNotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class GarmentClient {

    @Value("${origin.services.garment-url:http://localhost:8083}")
    private String garmentServiceUrl;

    public GarmentUnitClientResponse getGarmentUnitById(Long garmentUnitId) {
        try {
            GarmentUnitClientResponse response = RestClient.create(garmentServiceUrl)
                    .get()
                    .uri("/api/garment-units/{id}", garmentUnitId)
                    .retrieve()
                    .body(GarmentUnitClientResponse.class);

            if (response == null) {
                throw new ResourceNotFoundException("Prenda no encontrada");
            }

            return response;
        } catch (ResourceNotFoundException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new ResourceNotFoundException("No se pudo consultar la prenda indicada", exception);
        }
    }
}