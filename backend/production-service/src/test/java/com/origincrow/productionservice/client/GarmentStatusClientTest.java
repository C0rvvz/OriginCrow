package com.origincrow.productionservice.client;

import com.origincrow.productionservice.exception.BusinessException;
import com.origincrow.productionservice.exception.ResourceNotFoundException;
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

class GarmentStatusClientTest {

    private HttpServer server;
    private GarmentStatusClient client;
    private final AtomicReference<String> lastPatchBody = new AtomicReference<>();

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);

        server.createContext("/api/garment-units/1", exchange -> respond(exchange, 200,
                "{\"id\":1,\"estadoProduccion\":\"EN_CALIDAD\",\"estadoComercial\":\"NO_DISPONIBLE\",\"ubicacionActual\":\"PRODUCCION\"}"));

        server.createContext("/api/garment-units/1/status", exchange -> {
            lastPatchBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            respond(exchange, 200,
                    "{\"id\":1,\"estadoProduccion\":\"APROBADA\",\"estadoComercial\":\"NO_DISPONIBLE\",\"ubicacionActual\":\"PRODUCCION\"}");
        });

        server.createContext("/api/garment-units/2/status", exchange -> respond(exchange, 400,
                "{\"mensaje\":\"No se puede pasar la prenda de CREADA a APROBADA\",\"estado\":400}"));

        server.createContext("/api/garment-units/404", exchange -> respond(exchange, 404,
                "{\"mensaje\":\"Prenda no encontrada\",\"estado\":404}"));

        server.start();
        client = new GarmentStatusClient("http://127.0.0.1:" + server.getAddress().getPort());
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
    @DisplayName("Consulta el estado de una prenda")
    void getsGarment() {
        assertThat(client.getGarment(1L).estadoProduccion()).isEqualTo("EN_CALIDAD");
    }

    @Test
    @DisplayName("Envía el nuevo estado de producción")
    void updatesStatus() {
        assertThat(client.updateProductionStatus(1L, "APROBADA").estadoProduccion()).isEqualTo("APROBADA");
        assertThat(lastPatchBody.get()).contains("\"estadoProduccion\":\"APROBADA\"");
    }

    @Test
    @DisplayName("Traduce los errores de garment-service con su mismo mensaje")
    void translatesErrors() {
        assertThatThrownBy(() -> client.updateProductionStatus(2L, "APROBADA"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("No se puede pasar la prenda de CREADA a APROBADA");

        assertThatThrownBy(() -> client.getGarment(404L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("Si el servicio no responde, lanza un error de negocio claro")
    void failsWhenServiceIsDown() {
        GarmentStatusClient offline = new GarmentStatusClient("http://127.0.0.1:1");

        assertThatThrownBy(() -> offline.getGarment(1L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("No se pudo comunicar");
    }
}
