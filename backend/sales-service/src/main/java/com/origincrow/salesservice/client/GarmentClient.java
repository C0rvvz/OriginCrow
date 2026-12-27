package com.origincrow.salesservice.client;

import com.origincrow.salesservice.exception.BusinessException;
import com.origincrow.salesservice.exception.ResourceNotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.util.Map;

/**
 * Marca y libera la venta de una prenda en garment-service (rutas internas).
 * garment-service hace la marca de forma atómica: si dos ventas de la misma prenda
 * llegan a la vez, solo una tiene éxito.
 */
@Component
public class GarmentClient {

    private static final String SERVICIO_NO_DISPONIBLE = "No se pudo comunicar con el servicio de prendas";

    private final RestClient restClient;

    public GarmentClient(@Value("${origin.services.garment-url:http://localhost:8083}") String garmentServiceUrl) {
        this.restClient = RestClient.create(garmentServiceUrl);
    }

    public GarmentStatusResponse markAsSold(Long garmentUnitId, String canalVenta) {
        return post("/api/garment-units/{id}/sell", garmentUnitId, canalVenta);
    }

    public GarmentStatusResponse releaseSale(Long garmentUnitId, String canalVenta) {
        return post("/api/garment-units/{id}/release-sale", garmentUnitId, canalVenta);
    }

    private GarmentStatusResponse post(String uri, Long garmentUnitId, String canalVenta) {
        try {
            return restClient.post()
                    .uri(uri, garmentUnitId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("canalVenta", canalVenta))
                    .retrieve()
                    .body(GarmentStatusResponse.class);
        } catch (RestClientResponseException exception) {
            throw translate(exception);
        } catch (RestClientException exception) {
            throw new BusinessException(SERVICIO_NO_DISPONIBLE);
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
