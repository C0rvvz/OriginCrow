package com.origincrow.productionservice.client;

import com.origincrow.productionservice.exception.BusinessException;
import com.origincrow.productionservice.exception.ResourceNotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.util.Map;

/**
 * Consulta y cambia el estado de producción de una prenda en garment-service.
 * Las reglas de qué cambio es válido viven en garment-service; aquí solo se
 * traduce su respuesta de error a una excepción con el mismo mensaje.
 */
@Component
public class GarmentStatusClient {

    private static final String SERVICIO_NO_DISPONIBLE = "No se pudo comunicar con el servicio de prendas";

    private final RestClient restClient;

    public GarmentStatusClient(@Value("${origin.services.garment-url:http://localhost:8083}") String garmentServiceUrl) {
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

    public GarmentStatusResponse updateProductionStatus(Long garmentUnitId, String estadoProduccion) {
        try {
            return restClient.patch()
                    .uri("/api/garment-units/{id}/status", garmentUnitId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("estadoProduccion", estadoProduccion))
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
