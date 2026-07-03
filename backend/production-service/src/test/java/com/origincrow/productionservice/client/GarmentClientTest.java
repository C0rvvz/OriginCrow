package com.origincrow.productionservice.client;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

class GarmentClientTest {

    private HttpServer server;
    private GarmentClient garmentClient;
    private final AtomicInteger createdGarments = new AtomicInteger(0);

    @BeforeEach
    void setUp() throws IOException {
        createdGarments.set(0);

        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);

        server.createContext("/api/garment-units/collection/14", exchange ->
                writeJson(exchange, 200, """
                        [
                          {
                            "id": 1,
                            "productId": 11,
                            "collectionId": 14,
                            "designId": 14,
                            "talla": "M",
                            "color": "Negro",
                            "numeroEdicion": 1
                          }
                        ]
                        """)
        );

        server.createContext("/api/garment-units/product/11", exchange ->
                writeJson(exchange, 200, """
                        [
                          {
                            "id": 1,
                            "productId": 11,
                            "collectionId": 14,
                            "designId": 14,
                            "talla": "M",
                            "color": "Negro",
                            "numeroEdicion": 1
                          },
                          {
                            "id": 2,
                            "productId": 11,
                            "collectionId": 14,
                            "designId": 14,
                            "talla": "L",
                            "color": "Negro",
                            "numeroEdicion": 2
                          }
                        ]
                        """)
        );

        server.createContext("/api/garment-units/collection/99", exchange ->
                writeJson(exchange, 500, """
                        {
                          "error": "Internal Server Error"
                        }
                        """)
        );

        server.createContext("/api/garment-units/product/99", exchange ->
                writeJson(exchange, 500, """
                        {
                          "error": "Internal Server Error"
                        }
                        """)
        );

        server.createContext("/api/garment-units", exchange -> {
            if ("POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                createdGarments.incrementAndGet();
                writeJson(exchange, 201, "{}");
            } else {
                writeJson(exchange, 405, "{}");
            }
        });

        server.start();

        String garmentUrl = "http://127.0.0.1:" + server.getAddress().getPort();

        garmentClient = new GarmentClient();
        ReflectionTestUtils.setField(garmentClient, "garmentServiceUrl", garmentUrl);
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    @Test
    @DisplayName("Debe consultar prendas por coleccion")
    void getGarmentsByCollectionShouldReturnGarments() {
        List<GarmentUnitClientResponse> response = garmentClient.getGarmentsByCollection(14L);

        assertThat(response).hasSize(1);
        assertThat(response.get(0).id()).isEqualTo(1L);
        assertThat(response.get(0).collectionId()).isEqualTo(14L);
        assertThat(response.get(0).productId()).isEqualTo(11L);
    }

    @Test
    @DisplayName("Debe consultar prendas por producto")
    void getGarmentsByProductShouldReturnGarments() {
        List<GarmentUnitClientResponse> response = garmentClient.getGarmentsByProduct(11L);

        assertThat(response).hasSize(2);
        assertThat(response.get(0).productId()).isEqualTo(11L);
        assertThat(response.get(1).numeroEdicion()).isEqualTo(2);
    }

    @Test
    @DisplayName("Debe retornar lista vacia si falla consulta por coleccion")
    void getGarmentsByCollectionShouldReturnEmptyListWhenServiceFails() {
        List<GarmentUnitClientResponse> response = garmentClient.getGarmentsByCollection(99L);

        assertThat(response).isEmpty();
    }

    @Test
    @DisplayName("Debe retornar lista vacia si falla consulta por producto")
    void getGarmentsByProductShouldReturnEmptyListWhenServiceFails() {
        List<GarmentUnitClientResponse> response = garmentClient.getGarmentsByProduct(99L);

        assertThat(response).isEmpty();
    }

    @Test
    @DisplayName("Debe crear una prenda individual")
    void createGarmentUnitShouldCallGarmentService() {
        GarmentUnitClientRequest request = new GarmentUnitClientRequest(
                11L,
                14L,
                14L,
                "M",
                "Negro",
                1,
                "PRODUCCION",
                1L
        );

        garmentClient.createGarmentUnit(request);

        assertThat(createdGarments.get()).isEqualTo(1);
    }

    private void writeJson(com.sun.net.httpserver.HttpExchange exchange, int status, String body)
            throws IOException {
        byte[] response = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, response.length);

        try (OutputStream outputStream = exchange.getResponseBody()) {
            outputStream.write(response);
        }
    }
}