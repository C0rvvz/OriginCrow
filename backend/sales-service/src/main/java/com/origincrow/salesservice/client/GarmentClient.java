package com.origincrow.salesservice.client;

import com.origincrow.salesservice.exception.BusinessException;
import com.origincrow.salesservice.exception.ResourceNotFoundException;
import com.origincrow.salesservice.exception.ServiceUnavailableException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.util.Map;
import java.util.function.Supplier;

/**
 * Cambia el estado comercial de una prenda en garment-service (rutas internas, el API
 * Gateway no las expone). garment-service hace cada cambio de forma atómica: si dos
 * ventas o reservas de la misma prenda llegan a la vez, solo una tiene éxito.
 */
@Component
public class GarmentClient {

    private static final String SERVICIO_NO_DISPONIBLE = "No se pudo comunicar con el servicio de prendas";

    private final RestClient restClient;

    public GarmentClient(@Value("${origin.services.garment-url:http://localhost:8083}") String garmentServiceUrl) {
        this.restClient = RestClient.create(garmentServiceUrl);
    }

    // ---------- Venta física (Parte 2) ----------

    public GarmentStatusResponse markAsSold(Long garmentUnitId, String canalVenta) {
        return postWithChannel("/api/garment-units/{id}/sell", garmentUnitId, canalVenta);
    }

    public GarmentStatusResponse releaseSale(Long garmentUnitId, String canalVenta) {
        return postWithChannel("/api/garment-units/{id}/release-sale", garmentUnitId, canalVenta);
    }

    // ---------- Pedidos online (Parte 3) ----------

    /** DISPONIBLE -> RESERVADA. Falla con el motivo si la prenda no se puede reservar. */
    public GarmentStatusResponse reserve(Long garmentUnitId) {
        return post("/api/garment-units/{id}/reserve", garmentUnitId);
    }

    /** RESERVADA -> VENDIDA, cuando el pedido se paga. */
    public GarmentStatusResponse confirmReservation(Long garmentUnitId) {
        return post("/api/garment-units/{id}/confirm-reservation", garmentUnitId);
    }

    /** RESERVADA -> DISPONIBLE, cuando el pedido se cancela o vence. */
    public GarmentStatusResponse releaseReservation(Long garmentUnitId) {
        return post("/api/garment-units/{id}/release-reservation", garmentUnitId);
    }

    /** VENDIDA -> ENTREGADA (ubicación CLIENTE), cuando el pedido llega al cliente. */
    public GarmentStatusResponse markDelivered(Long garmentUnitId) {
        return call(() -> restClient.patch()
                .uri("/api/garment-units/{id}/status", garmentUnitId)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("estadoComercial", "ENTREGADA", "ubicacionActual", "CLIENTE"))
                .retrieve()
                .body(GarmentStatusResponse.class));
    }

    private GarmentStatusResponse post(String uri, Long garmentUnitId) {
        return call(() -> restClient.post()
                .uri(uri, garmentUnitId)
                .retrieve()
                .body(GarmentStatusResponse.class));
    }

    private GarmentStatusResponse postWithChannel(String uri, Long garmentUnitId, String canalVenta) {
        return call(() -> restClient.post()
                .uri(uri, garmentUnitId)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("canalVenta", canalVenta))
                .retrieve()
                .body(GarmentStatusResponse.class));
    }

    private GarmentStatusResponse call(Supplier<GarmentStatusResponse> request) {
        try {
            return request.get();
        } catch (RestClientResponseException exception) {
            throw translate(exception);
        } catch (RestClientException exception) {
            throw new ServiceUnavailableException(SERVICIO_NO_DISPONIBLE, exception);
        }
    }

    private RuntimeException translate(RestClientResponseException exception) {
        if (exception.getStatusCode().value() == HttpStatus.NOT_FOUND.value()) {
            return new ResourceNotFoundException("Prenda no encontrada");
        }

        if (exception.getStatusCode().is5xxServerError()) {
            return new ServiceUnavailableException(SERVICIO_NO_DISPONIBLE);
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
