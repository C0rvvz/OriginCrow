package com.origincrow.inventoryservice.client;

import com.origincrow.inventoryservice.exception.BusinessException;
import com.origincrow.inventoryservice.exception.ResourceNotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.util.Map;

/**
 * Consulta y actualiza la ubicación de una prenda en garment-service.
 * Las reglas (por ejemplo, que solo una prenda aprobada puede estar disponible)
 * viven en garment-service; aquí se propaga su mensaje de error.
 */
@Component
public class GarmentClient {

    private static final String SERVICIO_NO_DISPONIBLE = "No se pudo comunicar con el servicio de prendas";

    private final RestClient restClient;

    public GarmentClient(@Value("${origin.services.garment-url:http://localhost:8083}") String garmentServiceUrl) {
        this.restClient = RestClient.create(garmentServiceUrl);
    }

    public GarmentStatusResponse getGarment(Long garmentUnitId) {
        try {
            GarmentStatusResponse response = restClient.get()
                    .uri("/api/garment-units/{id}", garmentUnitId)
                    .retrieve()
                    .body(GarmentStatusResponse.class);

            if (response == null) {
                throw new ResourceNotFoundException("Prenda no encontrada");
            }

            return response;
        } catch (RestClientResponseException exception) {
            throw translate(exception);
        } catch (RestClientException exception) {
            throw new BusinessException(SERVICIO_NO_DISPONIBLE, exception);
        }
    }

    public GarmentStatusResponse updateLocation(Long garmentUnitId, String ubicacionActual, String estadoComercial) {
        try {
            return restClient.patch()
                    .uri("/api/garment-units/{id}/status", garmentUnitId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of(
                            "ubicacionActual", ubicacionActual,
                            "estadoComercial", estadoComercial
                    ))
                    .retrieve()
                    .body(GarmentStatusResponse.class);
        } catch (RestClientResponseException exception) {
            throw translate(exception);
        } catch (RestClientException exception) {
            throw new BusinessException(SERVICIO_NO_DISPONIBLE, exception);
        }
    }

    private RuntimeException translate(RestClientResponseException exception) {
        if (exception.getStatusCode().value() == HttpStatus.NOT_FOUND.value()) {
            return new ResourceNotFoundException("Prenda no encontrada");
        }

        String mensaje = null;

        try {
            RemoteError remoteError = exception.getResponseBodyAs(RemoteError.class);
            mensaje = remoteError == null ? null : remoteError.mensaje();
        } catch (RuntimeException ignored) {
            // El cuerpo no tenía el formato esperado: se usa el mensaje genérico.
        }

        return new BusinessException(mensaje == null || mensaje.isBlank() ? SERVICIO_NO_DISPONIBLE : mensaje);
    }

    record RemoteError(String mensaje) {
    }
}
