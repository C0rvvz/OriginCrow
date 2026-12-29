package com.origincrow.authservice.client;

import com.origincrow.authservice.exception.BusinessException;
import com.origincrow.authservice.exception.ServicioNoDisponibleException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.util.Map;

/**
 * Llama a sales-service por su ruta interna (no pasa por el API Gateway) para borrar los datos de
 * contacto de los pedidos de un cliente que elimina su cuenta.
 */
@Component
public class VentasClient {

    private static final String NO_DISPONIBLE = "No pudimos eliminar tu cuenta en este momento. Intenta de nuevo en unos minutos.";

    private final RestClient http;

    public VentasClient(@Value("${origin.services.sales-url:http://localhost:8087}") String url) {
        SimpleClientHttpRequestFactory f = new SimpleClientHttpRequestFactory();
        f.setConnectTimeout(5000);
        f.setReadTimeout(15000);
        this.http = RestClient.builder().baseUrl(url).requestFactory(f).build();
    }

    /** Devuelve cuántos pedidos se anonimizaron. Si el cliente tiene pedidos en camino, lanza BusinessException con el motivo. */
    @SuppressWarnings("unchecked")
    public int anonimizarCliente(Long userId) {
        try {
            Map<String, Object> r = http.post().uri("/internal/clientes/{id}/anonimizar", userId)
                    .retrieve().body(Map.class);
            Object n = r == null ? null : r.get("pedidos");
            return n instanceof Number num ? num.intValue() : 0;
        } catch (RestClientResponseException e) {
            if (e.getStatusCode().value() == 400) {
                Map<String, Object> cuerpo = e.getResponseBodyAs(Map.class);
                Object m = cuerpo == null ? null : cuerpo.get("mensaje");
                throw new BusinessException(m != null ? m.toString() : "No pudimos eliminar tu cuenta todavía.", e);
            }
            throw new ServicioNoDisponibleException(NO_DISPONIBLE, e);
        } catch (RestClientException e) {
            throw new ServicioNoDisponibleException(NO_DISPONIBLE, e);
        }
    }
}
