package com.origincrow.productionservice.client;

import com.origincrow.productionservice.exception.ResourceNotFoundException;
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

class CatalogClientTest {

    private HttpServer server;
    private CatalogClient catalogClient;

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);

        server.createContext("/api/collections/14", exchange ->
                writeJson(exchange, 200, """
                        {
                          "id": 14,
                          "nombre": "Coleccion Prueba",
                          "limiteUnidades": 100
                        }
                        """)
        );

        server.createContext("/api/products/11", exchange ->
                writeJson(exchange, 200, """
                        {
                          "id": 11,
                          "nombre": "Camiseta Oversize Negra",
                          "limiteUnidades": 5,
                          "collectionId": 14,
                          "designId": 14
                        }
                        """)
        );

        server.createContext("/api/collections/99", exchange ->
                writeJson(exchange, 200, "")
        );

        server.createContext("/api/products/99", exchange ->
                writeJson(exchange, 500, """
                        {
                          "error": "Internal Server Error"
                        }
                        """)
        );

        server.start();

        String catalogUrl = "http://127.0.0.1:" + server.getAddress().getPort();

        catalogClient = new CatalogClient();
        ReflectionTestUtils.setField(catalogClient, "catalogServiceUrl", catalogUrl);
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    @Test
    @DisplayName("Debe consultar una coleccion correctamente")
    void getCollectionShouldReturnCollection() {
        CollectionClientResponse response = catalogClient.getCollection(14L);

        assertThat(response).isNotNull();
        assertThat(response.id()).isEqualTo(14L);
        assertThat(response.nombre()).isEqualTo("Coleccion Prueba");
        assertThat(response.limiteUnidades()).isEqualTo(100);
    }

    @Test
    @DisplayName("Debe consultar un producto correctamente")
    void getProductShouldReturnProduct() {
        ProductClientResponse response = catalogClient.getProduct(11L);

        assertThat(response).isNotNull();
        assertThat(response.id()).isEqualTo(11L);
        assertThat(response.nombre()).isEqualTo("Camiseta Oversize Negra");
        assertThat(response.limiteUnidades()).isEqualTo(5);
        assertThat(response.collectionId()).isEqualTo(14L);
        assertThat(response.designId()).isEqualTo(14L);
    }

    @Test
    @DisplayName("Debe lanzar excepción si la colección retorna cuerpo vacío")
    void getCollectionShouldThrowWhenResponseIsEmpty() {
        assertThatThrownBy(() -> catalogClient.getCollection(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("no encontrada");
    }

    @Test
    @DisplayName("Debe lanzar excepción si falla la consulta del producto")
    void getProductShouldThrowWhenServiceFails() {
        assertThatThrownBy(() -> catalogClient.getProduct(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("No se pudo consultar el producto indicado");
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