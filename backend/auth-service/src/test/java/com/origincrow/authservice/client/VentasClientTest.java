package com.origincrow.authservice.client;

import com.origincrow.authservice.exception.BusinessException;
import com.origincrow.authservice.exception.ServicioNoDisponibleException;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class VentasClientTest {

    private HttpServer servidor;

    private String responder(int estado, String cuerpo) throws IOException {
        servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        servidor.createContext("/internal/clientes/7/anonimizar", ex -> {
            byte[] b = cuerpo.getBytes(StandardCharsets.UTF_8);
            ex.getResponseHeaders().add("Content-Type", "application/json");
            ex.sendResponseHeaders(estado, b.length);
            ex.getResponseBody().write(b);
            ex.close();
        });
        servidor.start();
        return "http://127.0.0.1:" + servidor.getAddress().getPort();
    }

    @AfterEach
    void apagar() {
        if (servidor != null) servidor.stop(0);
    }

    @Test
    @DisplayName("Devuelve cuántos pedidos quedaron sin datos personales")
    void ok() throws IOException {
        assertEquals(3, new VentasClient(responder(200, "{\"pedidos\":3}")).anonimizarCliente(7L));
    }

    @Test
    @DisplayName("Si ventas dice que hay pedidos en camino, pasa el mensaje tal cual")
    void pedidosEnCamino() throws IOException {
        VentasClient c = new VentasClient(responder(400, "{\"mensaje\":\"Tienes pedidos pagados que aún no recibes.\"}"));
        BusinessException e = assertThrows(BusinessException.class, () -> c.anonimizarCliente(7L));
        assertTrue(e.getMessage().contains("aún no recibes"));
    }

    @Test
    @DisplayName("Si ventas falla o no responde, avisa que intente más tarde")
    void noDisponible() throws IOException {
        VentasClient c = new VentasClient(responder(500, "{}"));
        assertThrows(ServicioNoDisponibleException.class, () -> c.anonimizarCliente(7L));
        assertThrows(ServicioNoDisponibleException.class, () -> new VentasClient("http://127.0.0.1:1").anonimizarCliente(7L));
    }
}
