package com.origincrow.salesservice.client;

import com.origincrow.salesservice.exception.BusinessException;
import com.origincrow.salesservice.exception.ResourceNotFoundException;
import com.origincrow.salesservice.exception.ServiceUnavailableException;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GarmentClientTest {

    private HttpServer server;
    private GarmentClient client;
    private final AtomicReference<String> lastPatchBody = new AtomicReference<>();

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);

        server.createContext("/api/garment-units/1", exchange -> respond(exchange, 200,
                "{\"id\":1,\"estadoProduccion\":\"EN_CALIDAD\",\"estadoComercial\":\"NO_DISPONIBLE\",\"ubicacionActual\":\"PRODUCCION\"}"));

        server.createContext("/api/garment-units/1/sell", exchange -> {
            lastPatchBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            respond(exchange, 200,
                    "{\"id\":1,\"estadoProduccion\":\"APROBADA\",\"estadoComercial\":\"NO_DISPONIBLE\",\"ubicacionActual\":\"PRODUCCION\"}");
        });

        server.createContext("/api/garment-units/2/sell", exchange -> respond(exchange, 400,
                "{\"mensaje\":\"La prenda ya fue vendida\",\"estado\":400}"));

        server.createContext("/api/garment-units/1/release-sale", exchange -> respond(exchange, 200,
                "{\"id\":1,\"estadoProduccion\":\"APROBADA\",\"estadoComercial\":\"DISPONIBLE\",\"ubicacionActual\":\"TIENDA_FISICA\"}"));

        server.createContext("/api/garment-units/404/sell", exchange -> respond(exchange, 404,
                "{\"mensaje\":\"Prenda no encontrada\",\"estado\":404}"));

        server.createContext("/api/garment-units/1/reserve", exchange -> respond(exchange, 200,
                "{\"id\":1,\"productId\":7,\"talla\":\"M\",\"color\":\"Negro\",\"numeroEdicion\":3,"
                        + "\"estadoComercial\":\"RESERVADA\",\"ubicacionActual\":\"BODEGA\"}"));

        server.createContext("/api/garment-units/1/confirm-reservation", exchange -> respond(exchange, 200,
                "{\"id\":1,\"estadoComercial\":\"VENDIDA\"}"));

        server.createContext("/api/garment-units/1/release-reservation", exchange -> respond(exchange, 200,
                "{\"id\":1,\"estadoComercial\":\"DISPONIBLE\"}"));

        server.createContext("/api/garment-units/1/status", exchange -> {
            lastPatchBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            respond(exchange, 200, "{\"id\":1,\"estadoComercial\":\"ENTREGADA\",\"ubicacionActual\":\"CLIENTE\"}");
        });

        server.createContext("/api/garment-units/500/reserve", exchange -> respond(exchange, 500,
                "{\"mensaje\":\"Ocurrió un error inesperado\",\"estado\":500}"));

        server.start();
        client = new GarmentClient("http://127.0.0.1:" + server.getAddress().getPort());
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    private static void respond(com.sun.net.httpserver.HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream output = exchange.getResponseBody()) {
            output.write(bytes);
        }
    }

    @Test
    @DisplayName("Libera una venta")
    void releasesSale() {
        assertThat(client.releaseSale(1L, "TIENDA_FISICA").estadoComercial()).isEqualTo("DISPONIBLE");
    }

    @Test
    @DisplayName("Marca la prenda como vendida enviando el canal")
    void updatesStatus() {
        assertThat(client.markAsSold(1L, "TIENDA_FISICA").estadoProduccion()).isEqualTo("APROBADA");
        assertThat(lastPatchBody.get()).contains("\"canalVenta\":\"TIENDA_FISICA\"");
    }

    @Test
    @DisplayName("Traduce los errores de garment-service con su mismo mensaje")
    void translatesErrors() {
        assertThatThrownBy(() -> client.markAsSold(2L, "TIENDA_FISICA"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("La prenda ya fue vendida");

        assertThatThrownBy(() -> client.markAsSold(404L, "TIENDA_FISICA"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("Si el servicio no responde, lanza un error de negocio claro")
    void failsWhenServiceIsDown() {
        GarmentClient offline = new GarmentClient("http://127.0.0.1:1");

        assertThatThrownBy(() -> offline.markAsSold(1L, "TIENDA_FISICA"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("No se pudo comunicar");
    }

    @Test
    @DisplayName("Reserva, confirma, libera y entrega prendas de pedidos online")
    void orderTransitions() {
        GarmentStatusResponse reserved = client.reserve(1L);
        assertThat(reserved.estadoComercial()).isEqualTo("RESERVADA");
        assertThat(reserved.productId()).isEqualTo(7L);
        assertThat(reserved.numeroEdicion()).isEqualTo(3);

        assertThat(client.confirmReservation(1L).estadoComercial()).isEqualTo("VENDIDA");
        assertThat(client.releaseReservation(1L).estadoComercial()).isEqualTo("DISPONIBLE");

        assertThat(client.markDelivered(1L).estadoComercial()).isEqualTo("ENTREGADA");
        assertThat(lastPatchBody.get()).contains("\"estadoComercial\":\"ENTREGADA\"").contains("\"ubicacionActual\":\"CLIENTE\"");
    }

    @Test
    @DisplayName("Un error 500 o un servicio caído se marcan como reintentables")
    void serverErrorsAreRetryable() {
        assertThatThrownBy(() -> client.reserve(500L))
                .isInstanceOf(ServiceUnavailableException.class);

        assertThatThrownBy(() -> new GarmentClient("http://127.0.0.1:1").confirmReservation(1L))
                .isInstanceOf(ServiceUnavailableException.class);
    }
}
