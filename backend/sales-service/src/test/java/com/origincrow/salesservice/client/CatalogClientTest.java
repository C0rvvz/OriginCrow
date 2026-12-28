package com.origincrow.salesservice.client;

import com.origincrow.salesservice.exception.ResourceNotFoundException;
import com.origincrow.salesservice.exception.ServiceUnavailableException;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CatalogClientTest {

    private HttpServer server;
    private CatalogClient client;

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/products/7", exchange -> respond(exchange, 200,
                "{\"id\":7,\"nombre\":\"Camiseta Cuervo\",\"precio\":120000.00,\"estado\":\"ACTIVO\",\"categoria\":\"Camiseta\"}"));
        server.createContext("/api/products/404", exchange -> respond(exchange, 404,
                "{\"mensaje\":\"Producto no encontrado\",\"estado\":404}"));
        server.createContext("/api/products/500", exchange -> respond(exchange, 500, "{}"));
        server.start();
        client = new CatalogClient("http://127.0.0.1:" + server.getAddress().getPort());
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    private static void respond(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream output = exchange.getResponseBody()) {
            output.write(bytes);
        }
    }

    @Test
    @DisplayName("Obtiene nombre, precio y estado del producto")
    void getsProduct() {
        ProductInfo product = client.getProduct(7L);

        assertThat(product.nombre()).isEqualTo("Camiseta Cuervo");
        assertThat(product.precio()).isEqualByComparingTo("120000");
        assertThat(product.estado()).isEqualTo("ACTIVO");
    }

    @Test
    @DisplayName("Traduce 404 a no encontrado y fallas del servicio a reintentables")
    void translatesErrors() {
        assertThatThrownBy(() -> client.getProduct(404L)).isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> client.getProduct(500L)).isInstanceOf(ServiceUnavailableException.class);
        assertThatThrownBy(() -> new CatalogClient("http://127.0.0.1:1").getProduct(7L))
                .isInstanceOf(ServiceUnavailableException.class);
    }
}
