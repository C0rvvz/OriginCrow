package com.origincrow.salesservice.service.impl;

import com.origincrow.salesservice.client.CatalogClient;
import com.origincrow.salesservice.client.GarmentClient;
import com.origincrow.salesservice.client.GarmentStatusResponse;
import com.origincrow.salesservice.client.ProductInfo;
import com.origincrow.salesservice.dto.CreateOrderRequest;
import com.origincrow.salesservice.dto.PayOrderRequest;
import com.origincrow.salesservice.exception.BusinessException;
import com.origincrow.salesservice.repository.CustomerOrderRepository;
import com.origincrow.salesservice.service.interfaces.OrderService;
import com.origincrow.salesservice.service.order.Requester;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Con los pagos de prueba apagados (tienda publicada en internet sin pasarela real),
 * nadie puede marcar prendas como vendidas: el pedido queda apartado sin cambios.
 */
@SpringBootTest(properties = "origin.orders.sandbox-payments=false")
class SandboxPaymentsOffTest {

    private static final Requester CLIENTE = new Requester(10L, "CLIENTE");

    @Autowired
    private OrderService orderService;

    @Autowired
    private CustomerOrderRepository orderRepository;

    @MockitoBean
    private GarmentClient garmentClient;

    @MockitoBean
    private CatalogClient catalogClient;

    @Test
    @DisplayName("Con los pagos de prueba apagados, pagar se rechaza y el pedido sigue pendiente")
    void payIsRejectedWhenSandboxIsOff() {
        when(garmentClient.reserve(301L)).thenReturn(new GarmentStatusResponse(301L, 7L, 1, "M", "Negro", "APROBADA", "RESERVADA", "BODEGA"));
        when(catalogClient.getProduct(7L)).thenReturn(new ProductInfo(7L, "Camiseta Cuervo", new BigDecimal("120000"), "ACTIVO"));
        Long id = orderService.createOrder(new CreateOrderRequest(List.of(301L), "Juan Pérez", "3001234567",
                "Calle 10 # 20-30", "Medellín", null), CLIENTE).id();

        assertThatThrownBy(() -> orderService.payOrder(id, new PayOrderRequest("TARJETA", "APROBADO"), CLIENTE))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("todavía no están activos");

        assertThat(orderRepository.findById(id)).get().extracting("estado").isEqualTo("PENDIENTE_PAGO");
        verify(garmentClient, never()).confirmReservation(anyLong());
    }
}
