package com.origincrow.salesservice.controller;

import com.origincrow.salesservice.dto.OrderResponse;
import com.origincrow.salesservice.dto.PayOrderRequest;
import com.origincrow.salesservice.dto.UpdateOrderStatusRequest;
import com.origincrow.salesservice.exception.ResourceNotFoundException;
import com.origincrow.salesservice.service.interfaces.OrderService;
import com.origincrow.salesservice.service.order.Requester;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(OrderController.class)
class OrderControllerTest {

    private static final String VALID_ORDER = """
            {"garmentUnitIds":[101],"nombreDestinatario":"Juan","telefono":"300",
             "direccionEnvio":"Calle 1","ciudad":"Medellín"}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private OrderService orderService;

    @MockitoBean
    private com.origincrow.salesservice.seguridad.CaptchaService captcha;

    @Test
    @DisplayName("Sin la verificación 'no soy un robot' no aparta prendas ni cobra")
    void sinCaptchaNoHacePedidoNiPago() throws Exception {
        org.mockito.Mockito.doThrow(new com.origincrow.salesservice.seguridad.CaptchaException("Confirma que no eres un robot y vuelve a intentarlo."))
                .when(captcha).validar(org.mockito.ArgumentMatchers.isNull(), any());
        mockMvc.perform(post("/api/orders").header("X-User-Id", "10").header("X-User-Role", "CLIENTE")
                        .contentType(APPLICATION_JSON).content(VALID_ORDER))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("CAPTCHA"));
        mockMvc.perform(post("/api/orders/5/pay").header("X-User-Id", "10").header("X-User-Role", "CLIENTE")
                        .contentType(APPLICATION_JSON).content("{\"metodoPago\":\"TARJETA\",\"simularResultado\":\"APROBADO\"}"))
                .andExpect(status().isBadRequest());
        org.mockito.Mockito.verifyNoInteractions(orderService);
        mockMvc.perform(post("/api/orders").header("X-User-Id", "10").header("X-User-Role", "CLIENTE")
                        .header("X-Captcha", "token-bueno").header("X-Real-IP", "1.2.3.4")
                        .contentType(APPLICATION_JSON).content(VALID_ORDER));
        org.mockito.Mockito.verify(captcha).validar("token-bueno", "1.2.3.4");
    }

    @Test
    @DisplayName("POST /api/orders crea el pedido con el usuario que envía el gateway y responde 201")
    void createsOrderWithGatewayUser() throws Exception {
        when(orderService.createOrder(any(), eq(new Requester(10L, "CLIENTE")))).thenReturn(order("PENDIENTE_PAGO"));

        mockMvc.perform(post("/api/orders")
                        .header("X-User-Id", "10")
                        .header("X-User-Role", "CLIENTE")
                        .contentType(APPLICATION_JSON)
                        .content(VALID_ORDER))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("PENDIENTE_PAGO"))
                .andExpect(jsonPath("$.items[0].garmentUnitId").value(101));
    }

    @Test
    @DisplayName("POST /api/orders valida prendas y datos de envío")
    void validatesOrder() throws Exception {
        mockMvc.perform(post("/api/orders")
                        .header("X-User-Id", "10")
                        .contentType(APPLICATION_JSON)
                        .content("{\"garmentUnitIds\":[],\"nombreDestinatario\":\"Juan\",\"telefono\":\"300\","
                                + "\"direccionEnvio\":\"Calle 1\",\"ciudad\":\"Medellín\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("El pedido debe tener al menos una prenda"));

        mockMvc.perform(post("/api/orders")
                        .header("X-User-Id", "10")
                        .contentType(APPLICATION_JSON)
                        .content("{\"garmentUnitIds\":[1,2,3,4,5,6],\"nombreDestinatario\":\"Juan\",\"telefono\":\"300\","
                                + "\"direccionEnvio\":\"Calle 1\",\"ciudad\":\"Medellín\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("Un pedido puede tener máximo 5 prendas"));

        verify(orderService, never()).createOrder(any(), any());
    }

    @Test
    @DisplayName("Pagar, cancelar sin cuerpo, listar y actualizar el envío llegan al servicio")
    void otherEndpoints() throws Exception {
        Requester cliente = new Requester(10L, "CLIENTE");
        when(orderService.payOrder(eq(5L), eq(new PayOrderRequest("TARJETA", "APROBADO")), eq(cliente)))
                .thenReturn(order("PAGADO"));
        when(orderService.cancelOrder(eq(5L), isNull(), eq(cliente))).thenReturn(order("CANCELADO"));
        when(orderService.getMyOrders(cliente)).thenReturn(List.of(order("PAGADO")));
        when(orderService.getAllOrders("PAGADO")).thenReturn(List.of(order("PAGADO")));
        when(orderService.updateShippingStatus(eq(5L), eq(new UpdateOrderStatusRequest("ENVIADO", "G-1"))))
                .thenReturn(order("ENVIADO"));

        mockMvc.perform(post("/api/orders/5/pay")
                        .header("X-User-Id", "10").header("X-User-Role", "CLIENTE")
                        .contentType(APPLICATION_JSON)
                        .content("{\"metodoPago\":\"TARJETA\",\"simularResultado\":\"APROBADO\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("PAGADO"));

        mockMvc.perform(post("/api/orders/5/cancel").header("X-User-Id", "10").header("X-User-Role", "CLIENTE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("CANCELADO"));

        mockMvc.perform(get("/api/orders/my").header("X-User-Id", "10").header("X-User-Role", "CLIENTE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].estado").value("PAGADO"));

        mockMvc.perform(get("/api/orders").param("estado", "PAGADO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mockMvc.perform(patch("/api/orders/5/status")
                        .contentType(APPLICATION_JSON)
                        .content("{\"estado\":\"ENVIADO\",\"numeroGuia\":\"G-1\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("ENVIADO"));
    }

    @Test
    @DisplayName("Un pedido ajeno responde 404")
    void foreignOrderIsNotFound() throws Exception {
        when(orderService.getOrder(eq(9L), any())).thenThrow(new ResourceNotFoundException("Pedido no encontrado"));

        mockMvc.perform(get("/api/orders/9").header("X-User-Id", "10").header("X-User-Role", "CLIENTE"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("Pedido no encontrado"));
    }

    private static OrderResponse order(String estado) {
        return new OrderResponse(5L, 10L, estado, new BigDecimal("120000"), "Juan", "300", "Calle 1", "Medellín",
                null, null, null, null, null, null, LocalDateTime.now(), LocalDateTime.now().plusMinutes(30),
                null, null, null,
                List.of(new com.origincrow.salesservice.dto.OrderItemResponse(1L, 101L, 7L, "Camiseta", "M",
                        "Negro", 1, new BigDecimal("120000"), "RESERVADA")),
                new BigDecimal("120000"), BigDecimal.ZERO, BigDecimal.ZERO, null, 1800L,
                null, null, null, null, null, null, null, null, null, null, false);
    }
}
