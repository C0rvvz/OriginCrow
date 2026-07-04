package com.origincrow.qrservice.client;

import com.origincrow.qrservice.exception.ResourceNotFoundException;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GarmentClientTest {

    private HttpServer server;
    private GarmentClient garmentClient;

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.start();

        int port = server.getAddress().getPort();

        garmentClient = new GarmentClient();

        ReflectionTestUtils.setField(
                garmentClient,
                "garmentServiceUrl",
                "http://localhost:" + port
        );
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    @Test
    @DisplayName("Debe consultar una prenda existente")
    void getGarmentUnitByIdShouldReturnGarmentUnit() {
        server.createContext("/api/garment-units/72", exchange -> {
            String response = """
                    {
                      "id": 72,
                      "productId": 1,
                      "collectionId": 1,
                      "productionBatchId": 17,
                      "designId": 1,
                      "numeroEdicion": 1,
                      "talla": "M",
                      "color": "Negro",
                      "estadoProduccion": "CREADA",
                      "estadoComercial": "NO_DISPONIBLE",
                      "ubicacionActual": "PRODUCCION",
                      "fechaCreacion": "2026-07-04T10:00:00",
                      "fechaActualizacion": "2026-07-04T10:00:00"
                    }
                    """;

            writeJson(exchange, 200, response);
        });

        GarmentUnitClientResponse response = garmentClient.getGarmentUnitById(72L);

        assertThat(response).isNotNull();
        assertThat(response.id()).isEqualTo(72L);
        assertThat(response.productionBatchId()).isEqualTo(17L);
        assertThat(response.estadoProduccion()).isEqualTo("CREADA");
    }

    @Test
    @DisplayName("Debe lanzar excepción si la prenda retorna cuerpo vacío")
    void getGarmentUnitByIdShouldThrowWhenResponseIsEmpty() {
        server.createContext("/api/garment-units/99", exchange -> {
            writeJson(exchange, 200, "");
        });

        assertThatThrownBy(() -> garmentClient.getGarmentUnitById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Prenda no encontrada");
    }

    @Test
    @DisplayName("Debe lanzar excepción si no se puede consultar la prenda")
    void getGarmentUnitByIdShouldThrowWhenServiceFails() {
        server.createContext("/api/garment-units/100", exchange -> {
            writeJson(exchange, 500, """
                    {
                      "mensaje": "Error interno"
                    }
                    """);
        });

        assertThatThrownBy(() -> garmentClient.getGarmentUnitById(100L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("No se pudo consultar la prenda indicada");
    }

    private void writeJson(
            com.sun.net.httpserver.HttpExchange exchange,
            int status,
            String body
    ) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);

        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, bytes.length);

        try (OutputStream outputStream = exchange.getResponseBody()) {
            outputStream.write(bytes);
        }
    }
}