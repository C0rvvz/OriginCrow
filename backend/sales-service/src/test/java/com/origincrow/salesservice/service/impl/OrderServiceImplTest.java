package com.origincrow.salesservice.service.impl;

import com.origincrow.salesservice.client.CatalogClient;
import com.origincrow.salesservice.client.GarmentClient;
import com.origincrow.salesservice.client.GarmentStatusResponse;
import com.origincrow.salesservice.client.ProductInfo;
import com.origincrow.salesservice.dto.CreateOrderRequest;
import com.origincrow.salesservice.dto.OrderResponse;
import com.origincrow.salesservice.dto.PayOrderRequest;
import com.origincrow.salesservice.dto.TrackingStepRequest;
import com.origincrow.salesservice.dto.UpdateOrderStatusRequest;
import com.origincrow.salesservice.entity.Sale;
import com.origincrow.salesservice.exception.BusinessException;
import com.origincrow.salesservice.exception.ResourceNotFoundException;
import com.origincrow.salesservice.exception.ServiceUnavailableException;
import com.origincrow.salesservice.repository.CustomerOrderRepository;
import com.origincrow.salesservice.repository.SaleRepository;
import com.origincrow.salesservice.service.interfaces.OrderService;
import com.origincrow.salesservice.service.order.Requester;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Prueba el servicio de pedidos con una base de datos real (H2), incluidos los UPDATE
 * condicionales. Los otros microservicios se simulan y el reloj se controla a mano.
 */
@SpringBootTest
class OrderServiceImplTest {

    private static final Requester CLIENTE = new Requester(10L, "CLIENTE");
    private static final Requester OTRO_CLIENTE = new Requester(20L, "CLIENTE");
    private static final Requester ADMIN = new Requester(1L, "ADMINISTRADOR");

    @Autowired
    private OrderService orderService;

    @Autowired
    private CustomerOrderRepository orderRepository;

    @Autowired
    private SaleRepository saleRepository;

    @Autowired
    private MutableClock clock;

    @MockitoBean
    private GarmentClient garmentClient;

    @MockitoBean
    private CatalogClient catalogClient;

    @TestConfiguration
    static class ClockConfig {
        @Bean
        @Primary
        MutableClock mutableClock() {
            return new MutableClock(Instant.parse("2026-12-27T15:00:00Z"));
        }
    }

    @BeforeEach
    void setUp() {
        saleRepository.deleteAll();
        orderRepository.deleteAll();
        clock.set(Instant.parse("2026-12-27T15:00:00Z"));
        reset(garmentClient, catalogClient);

        when(garmentClient.reserve(101L)).thenReturn(garment(101L, 7L, "RESERVADA"));
        when(garmentClient.reserve(102L)).thenReturn(garment(102L, 8L, "RESERVADA"));
        when(garmentClient.confirmReservation(anyLong())).thenReturn(garment(101L, 7L, "VENDIDA"));
        when(garmentClient.releaseReservation(anyLong())).thenReturn(garment(101L, 7L, "DISPONIBLE"));
        when(catalogClient.getProduct(7L)).thenReturn(new ProductInfo(7L, "Camiseta Cuervo", new BigDecimal("120000"), "ACTIVO"));
        when(catalogClient.getProduct(8L)).thenReturn(new ProductInfo(8L, "Hoodie Origen", new BigDecimal("180000"), "ACTIVO"));
    }

    // ------------------------------------------------------------------ crear

    @Test
    @DisplayName("Crear: reserva las prendas, toma el precio del catálogo y deja el pedido pendiente 30 minutos")
    void createsPendingOrderWithCatalogPrices() {
        OrderResponse order = orderService.createOrder(request(101L, 102L), CLIENTE);

        assertThat(order.estado()).isEqualTo("PENDIENTE_PAGO");
        assertThat(order.customerId()).isEqualTo(10L);
        assertThat(order.total()).isEqualByComparingTo("300000");
        assertThat(order.fechaExpiracion()).isEqualTo(order.fechaCreacion().plusMinutes(30));
        assertThat(order.segundosParaPagar()).isEqualTo(1800L);
        assertThat(order.items()).extracting("nombreProducto").containsExactly("Camiseta Cuervo", "Hoodie Origen");
        assertThat(order.items()).extracting("estadoReserva").containsOnly("RESERVADA");
        assertThat(order.items().get(0).talla()).isEqualTo("M");
        verify(garmentClient).reserve(101L);
        verify(garmentClient).reserve(102L);
    }

    @Test
    @DisplayName("Crear: por debajo de $250.000 cobra el envío; desde ahí es gratis")
    void chargesShippingBelowFreeShippingMinimum() {
        OrderResponse order = orderService.createOrder(request(101L), CLIENTE);

        assertThat(order.subtotal()).isEqualByComparingTo("120000");
        assertThat(order.envio()).isEqualByComparingTo("12000");
        assertThat(order.descuento()).isEqualByComparingTo("0");
        assertThat(order.total()).isEqualByComparingTo("132000");
    }

    @Test
    @DisplayName("Crear: el cupón CROW10 descuenta el 10% del subtotal")
    void appliesCoupon() {
        CreateOrderRequest conCupon = new CreateOrderRequest(List.of(101L, 102L), "Juan Pérez", "3001234567",
                "Calle 10 # 20-30", "Medellín", null, " crow10 ");

        OrderResponse order = orderService.createOrder(conCupon, CLIENTE);

        assertThat(order.cupon()).isEqualTo("CROW10");
        assertThat(order.descuento()).isEqualByComparingTo("30000");
        assertThat(order.envio()).isEqualByComparingTo("0");
        assertThat(order.total()).isEqualByComparingTo("270000");
    }

    @Test
    @DisplayName("Crear: un cupón que no existe se rechaza antes de reservar prendas")
    void rejectsUnknownCouponBeforeReserving() {
        CreateOrderRequest conCupon = new CreateOrderRequest(List.of(101L), "Juan Pérez", "3001234567",
                "Calle 10 # 20-30", "Medellín", null, "GRATIS100");

        assertThatThrownBy(() -> orderService.createOrder(conCupon, CLIENTE))
                .hasMessageContaining("GRATIS100");
        verify(garmentClient, never()).reserve(anyLong());
    }

    @Test
    @DisplayName("Crear: si una prenda falla, libera las ya reservadas y devuelve el motivo")
    void releasesReservedGarmentsWhenOneFails() {
        when(garmentClient.reserve(102L)).thenThrow(new BusinessException("La prenda ya está reservada en otro pedido"));

        assertThatThrownBy(() -> orderService.createOrder(request(101L, 102L), CLIENTE))
                .isInstanceOf(BusinessException.class)
                .hasMessage("La prenda ya está reservada en otro pedido");

        verify(garmentClient).releaseReservation(101L);
        var saved = orderRepository.findAll();
        assertThat(saved).hasSize(1);
        assertThat(saved.get(0).getEstado()).isEqualTo("CANCELADO");
        assertThat(saved.get(0).getItems()).extracting("estadoReserva").containsOnly("LIBERADA");
    }

    @Test
    @DisplayName("Crear: si la primera prenda falla no queda ningún pedido guardado")
    void doesNotSaveAnythingWhenNothingWasReserved() {
        when(garmentClient.reserve(101L)).thenThrow(new BusinessException("La prenda ya fue vendida"));

        assertThatThrownBy(() -> orderService.createOrder(request(101L), CLIENTE))
                .hasMessage("La prenda ya fue vendida");

        assertThat(orderRepository.count()).isZero();
        verify(garmentClient, never()).releaseReservation(anyLong());
    }

    @Test
    @DisplayName("Crear: rechaza productos inactivos y libera la prenda")
    void rejectsInactiveProducts() {
        when(catalogClient.getProduct(7L)).thenReturn(new ProductInfo(7L, "Camiseta Cuervo", new BigDecimal("120000"), "INACTIVO"));

        assertThatThrownBy(() -> orderService.createOrder(request(101L), CLIENTE))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("ya no está a la venta");

        verify(garmentClient).releaseReservation(101L);
    }

    @Test
    @DisplayName("Crear: valida prendas repetidas, usuario y límite de pedidos sin pagar")
    void validatesRequest() {
        assertThatThrownBy(() -> orderService.createOrder(request(101L, 101L), CLIENTE))
                .hasMessageContaining("repetida");

        assertThatThrownBy(() -> orderService.createOrder(request(101L), new Requester(null, "CLIENTE")))
                .hasMessageContaining("identificar al usuario");

        for (long id = 201; id <= 203; id++) {
            when(garmentClient.reserve(id)).thenReturn(garment(id, 7L, "RESERVADA"));
            orderService.createOrder(request(id), CLIENTE);
        }

        assertThatThrownBy(() -> orderService.createOrder(request(101L), CLIENTE))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("3 pedidos sin pagar");
    }

    // ------------------------------------------------------------------ pagar

    @Test
    @DisplayName("Pago aprobado: pedido PAGADO, prendas VENDIDAS y una venta ONLINE por prenda")
    void approvedPaymentConfirmsGarmentsAndRegistersSales() {
        Long id = orderService.createOrder(request(101L, 102L), CLIENTE).id();

        OrderResponse paid = orderService.payOrder(id, new PayOrderRequest("tarjeta", "aprobado"), CLIENTE);

        assertThat(paid.estado()).isEqualTo("PAGADO");
        assertThat(paid.metodoPago()).isEqualTo("TARJETA");
        assertThat(paid.referenciaPago()).startsWith("SANDBOX-");
        assertThat(paid.fechaPago()).isNotNull();
        assertThat(paid.items()).extracting("estadoReserva").containsOnly("VENDIDA");
        verify(garmentClient).confirmReservation(101L);
        verify(garmentClient).confirmReservation(102L);

        List<Sale> sales = saleRepository.findAll();
        assertThat(sales).hasSize(2);
        assertThat(sales).extracting(Sale::getCanalVenta).containsOnly("ONLINE");
        assertThat(sales).extracting(Sale::getCustomerId).containsOnly(10L);
        assertThat(sales.stream().map(Sale::getTotal).reduce(BigDecimal.ZERO, BigDecimal::add))
                .isEqualByComparingTo("300000");
    }

    @Test
    @DisplayName("Pago rechazado: el pedido se cancela y las prendas se liberan")
    void rejectedPaymentCancelsAndReleases() {
        Long id = orderService.createOrder(request(101L), CLIENTE).id();

        OrderResponse result = orderService.payOrder(id, new PayOrderRequest("PSE", "RECHAZADO"), CLIENTE);

        assertThat(result.estado()).isEqualTo("CANCELADO");
        assertThat(result.motivoCancelacion()).contains("Pago rechazado");
        assertThat(result.items()).extracting("estadoReserva").containsOnly("LIBERADA");
        verify(garmentClient).releaseReservation(101L);
        verify(garmentClient, never()).confirmReservation(anyLong());
        assertThat(saleRepository.count()).isZero();
    }

    @Test
    @DisplayName("Pagar: solo el dueño, con datos válidos y una sola vez")
    void payValidations() {
        Long id = orderService.createOrder(request(101L), CLIENTE).id();

        assertThatThrownBy(() -> orderService.payOrder(id, new PayOrderRequest("TARJETA", "APROBADO"), OTRO_CLIENTE))
                .isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> orderService.payOrder(id, new PayOrderRequest("BITCOIN", "APROBADO"), CLIENTE))
                .hasMessageContaining("Método de pago no válido");
        assertThatThrownBy(() -> orderService.payOrder(id, new PayOrderRequest("TARJETA", "QUIZAS"), CLIENTE))
                .hasMessageContaining("Resultado a simular no válido");

        orderService.payOrder(id, new PayOrderRequest("TARJETA", "APROBADO"), CLIENTE);

        assertThatThrownBy(() -> orderService.payOrder(id, new PayOrderRequest("TARJETA", "APROBADO"), CLIENTE))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("estado: PAGADO");
    }

    @Test
    @DisplayName("Pagar después de los 30 minutos: la reserva venció y las prendas se liberan")
    void cannotPayAfterReservationExpires() {
        Long id = orderService.createOrder(request(101L), CLIENTE).id();
        clock.advance(Duration.ofMinutes(31));

        assertThatThrownBy(() -> orderService.payOrder(id, new PayOrderRequest("NEQUI", "APROBADO"), CLIENTE))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("venció");

        assertThat(orderService.getOrder(id, CLIENTE).estado()).isEqualTo("CANCELADO");
        verify(garmentClient).releaseReservation(101L);
        verify(garmentClient, never()).confirmReservation(anyLong());
    }

    // ------------------------------------------------------------------ vencer y reintentar

    @Test
    @DisplayName("La tarea programada cancela solo los pedidos vencidos")
    void expiresOnlyOverdueOrders() {
        Long viejo = orderService.createOrder(request(101L), CLIENTE).id();
        clock.advance(Duration.ofMinutes(20));
        Long nuevo = orderService.createOrder(request(102L), CLIENTE).id();
        clock.advance(Duration.ofMinutes(15));

        assertThat(orderService.expireOverdueOrders()).isEqualTo(1);

        assertThat(orderService.getOrder(viejo, CLIENTE).estado()).isEqualTo("CANCELADO");
        assertThat(orderService.getOrder(viejo, CLIENTE).motivoCancelacion()).contains("venció");
        assertThat(orderService.getOrder(nuevo, CLIENTE).estado()).isEqualTo("PENDIENTE_PAGO");
        verify(garmentClient).releaseReservation(101L);
        verify(garmentClient, never()).releaseReservation(102L);
    }

    @Test
    @DisplayName("Si garment-service no responde al liberar, la prenda queda pendiente y se reintenta")
    void retriesReleaseWhenGarmentServiceIsDown() {
        Long id = orderService.createOrder(request(101L), CLIENTE).id();
        when(garmentClient.releaseReservation(101L)).thenThrow(new ServiceUnavailableException("caído"));

        orderService.cancelOrder(id, "Me equivoqué de talla", CLIENTE);

        OrderResponse cancelled = orderService.getOrder(id, CLIENTE);
        assertThat(cancelled.estado()).isEqualTo("CANCELADO");
        assertThat(cancelled.motivoCancelacion()).isEqualTo("Cancelado por el cliente: Me equivoqué de talla");
        assertThat(cancelled.items().get(0).estadoReserva()).isEqualTo("RESERVADA");

        reset(garmentClient);
        when(garmentClient.releaseReservation(101L)).thenReturn(garment(101L, 7L, "DISPONIBLE"));

        assertThat(orderService.retryPendingReservations()).isEqualTo(1);
        assertThat(orderService.getOrder(id, CLIENTE).items().get(0).estadoReserva()).isEqualTo("LIBERADA");
    }

    @Test
    @DisplayName("Si no se confirma una prenda pagada, no se puede enviar hasta que el reintento la confirme")
    void retriesConfirmationAndThenShips() {
        Long id = orderService.createOrder(request(101L), CLIENTE).id();
        when(garmentClient.confirmReservation(101L)).thenThrow(new ServiceUnavailableException("caído"));

        OrderResponse paid = orderService.payOrder(id, new PayOrderRequest("TARJETA", "APROBADO"), CLIENTE);
        assertThat(paid.estado()).isEqualTo("PAGADO");
        assertThat(paid.items().get(0).estadoReserva()).isEqualTo("RESERVADA");

        assertThatThrownBy(() -> orderService.updateShippingStatus(id, new UpdateOrderStatusRequest("ENVIADO", "G-1")))
                .hasMessageContaining("aún no se confirmaron");

        reset(garmentClient);
        when(garmentClient.confirmReservation(101L)).thenReturn(garment(101L, 7L, "VENDIDA"));
        orderService.retryPendingReservations();

        OrderResponse shipped = orderService.updateShippingStatus(id, new UpdateOrderStatusRequest("enviado", " G-123 "));
        assertThat(shipped.estado()).isEqualTo("ENVIADO");
        assertThat(shipped.numeroGuia()).isEqualTo("G-123");

        OrderResponse delivered = orderService.updateShippingStatus(id, new UpdateOrderStatusRequest("ENTREGADO", null));
        assertThat(delivered.estado()).isEqualTo("ENTREGADO");
        assertThat(delivered.fechaEntrega()).isNotNull();
        verify(garmentClient).markDelivered(101L);
    }

    @Test
    @DisplayName("Envío: respeta el orden PAGADO -> ENVIADO -> ENTREGADO")
    void shippingRequiresOrder() {
        Long id = orderService.createOrder(request(101L), CLIENTE).id();

        assertThatThrownBy(() -> orderService.updateShippingStatus(id, new UpdateOrderStatusRequest("ENVIADO", null)))
                .hasMessageContaining("Solo un pedido PAGADO");
        assertThatThrownBy(() -> orderService.updateShippingStatus(id, new UpdateOrderStatusRequest("ENTREGADO", null)))
                .hasMessageContaining("Solo un pedido ENVIADO");
        assertThatThrownBy(() -> orderService.updateShippingStatus(id, new UpdateOrderStatusRequest("PERDIDO", null)))
                .hasMessageContaining("Usa ENVIADO o ENTREGADO");
    }

    // ------------------------------------------------------------------ seguimiento del envío y "no me llegó"

    private Long enviado() {
        Long id = orderService.createOrder(request(101L), CLIENTE).id();
        orderService.payOrder(id, new PayOrderRequest("TARJETA", "APROBADO"), CLIENTE);
        orderService.updateShippingStatus(id, new UpdateOrderStatusRequest("ENVIADO", "G-1"));
        return id;
    }

    @Test
    @DisplayName("Seguimiento: marcar un paso completa los anteriores; solo en pedidos ENVIADO y con pasos válidos")
    void marksTrackingSteps() {
        Long id = orderService.createOrder(request(101L), CLIENTE).id();
        assertThatThrownBy(() -> orderService.markTrackingStep(id, new TrackingStepRequest("RECOGIDO", null)))
                .hasMessageContaining("Solo se marcan pasos del envío en un pedido ENVIADO");

        Long env = enviado();
        OrderResponse r1 = orderService.markTrackingStep(env, new TrackingStepRequest("recogido", null));
        assertThat(r1.fechaRecogido()).isNotNull();
        assertThat(r1.fechaEnCamino()).isNull();

        clock.advance(Duration.ofHours(5));
        OrderResponse r2 = orderService.markTrackingStep(env, new TrackingStepRequest("EN_CIUDAD", " Llega mañana "));
        assertThat(r2.fechaRecogido()).isEqualTo(r1.fechaRecogido());
        assertThat(r2.fechaEnCamino()).isNotNull();
        assertThat(r2.fechaEnCiudad()).isNotNull();
        assertThat(r2.fechaEnReparto()).isNull();
        assertThat(r2.notaEnvio()).isEqualTo("Llega mañana");

        assertThatThrownBy(() -> orderService.markTrackingStep(env, new TrackingStepRequest("PERDIDO", null)))
                .hasMessageContaining("Paso no válido");
    }

    @Test
    @DisplayName("Transportadora y guía: se guardan al despachar y se pueden corregir después")
    void shippingInfo() {
        Long id = orderService.createOrder(request(101L), CLIENTE).id();
        assertThatThrownBy(() -> orderService.updateShippingInfo(id,
                new com.origincrow.salesservice.dto.ShippingInfoRequest("SERVIENTREGA", "123")))
                .hasMessageContaining("ENVIADO o ENTREGADO");

        Long env = enviado();
        OrderResponse r = orderService.updateShippingInfo(env,
                new com.origincrow.salesservice.dto.ShippingInfoRequest("interrapidisimo", " 240012345678 "));
        assertThat(r.transportadora()).isEqualTo("INTERRAPIDISIMO");
        assertThat(r.numeroGuia()).isEqualTo("240012345678");

        OrderResponse propio = orderService.updateShippingInfo(env,
                new com.origincrow.salesservice.dto.ShippingInfoRequest("PROPIO", ""));
        assertThat(propio.transportadora()).isEqualTo("PROPIO");
        assertThat(propio.numeroGuia()).isNull();
    }

    @Test
    @DisplayName("No me llegó: solo el dueño, solo si figura ENTREGADO, uno a la vez y dentro de 15 días")
    void notReceivedClaim() {
        Long id = enviado();
        assertThatThrownBy(() -> orderService.reportNotReceived(id, "No ha llegado nada", CLIENTE))
                .hasMessageContaining("figura como entregado");

        OrderResponse entregado = orderService.updateShippingStatus(id, new UpdateOrderStatusRequest("ENTREGADO", null));
        assertThat(entregado.puedeReclamar()).isTrue();

        assertThatThrownBy(() -> orderService.reportNotReceived(id, "No ha llegado nada", OTRO_CLIENTE))
                .isInstanceOf(ResourceNotFoundException.class);

        OrderResponse abierto = orderService.reportNotReceived(id, "  Dice entregado pero no me llegó  ", CLIENTE);
        assertThat(abierto.reclamoEstado()).isEqualTo("ABIERTO");
        assertThat(abierto.reclamoMotivo()).isEqualTo("Dice entregado pero no me llegó");
        assertThat(abierto.puedeReclamar()).isFalse();
        assertThatThrownBy(() -> orderService.reportNotReceived(id, "Otra vez lo mismo", CLIENTE))
                .hasMessageContaining("lo estamos revisando");

        OrderResponse resuelto = orderService.resolveNotReceived(id, "La transportadora lo reenvía mañana");
        assertThat(resuelto.reclamoEstado()).isEqualTo("RESUELTO");
        assertThat(resuelto.reclamoRespuesta()).isEqualTo("La transportadora lo reenvía mañana");
        assertThat(orderService.getOrder(id, CLIENTE).puedeReclamar()).isTrue();
        assertThatThrownBy(() -> orderService.resolveNotReceived(id, "otra"))
                .hasMessageContaining("no tiene un aviso");

        clock.advance(Duration.ofDays(16));
        assertThat(orderService.getOrder(id, CLIENTE).puedeReclamar()).isFalse();
        assertThatThrownBy(() -> orderService.reportNotReceived(id, "Sigue sin llegar", CLIENTE))
                .hasMessageContaining("Pasaron más de 15 días");
    }

    // ------------------------------------------------------------------ visibilidad y cancelación

    @Test
    @DisplayName("Un cliente solo ve y cancela sus pedidos; el personal ve y cancela todos")
    void visibilityAndCancellation() {
        Long mio = orderService.createOrder(request(101L), CLIENTE).id();
        Long otro = orderService.createOrder(request(102L), OTRO_CLIENTE).id();

        assertThat(orderService.getMyOrders(CLIENTE)).extracting(OrderResponse::id).containsExactly(mio);
        assertThatThrownBy(() -> orderService.getOrder(otro, CLIENTE)).isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> orderService.cancelOrder(otro, null, CLIENTE)).isInstanceOf(ResourceNotFoundException.class);

        assertThat(orderService.getAllOrders(null)).hasSize(2);
        assertThat(orderService.getAllOrders("pendiente_pago")).hasSize(2);
        assertThatThrownBy(() -> orderService.getAllOrders("PERDIDO")).hasMessageContaining("no válido");

        OrderResponse cancelled = orderService.cancelOrder(otro, null, ADMIN);
        assertThat(cancelled.motivoCancelacion()).isEqualTo("Cancelado por el personal");
        assertThatThrownBy(() -> orderService.cancelOrder(otro, null, ADMIN)).hasMessageContaining("estado: CANCELADO");
    }

    // ------------------------------------------------------------------ utilidades

    // ------------------------------------------------------------------ eliminar cuenta

    @Test
    @DisplayName("Eliminar cuenta: cancela lo pendiente, libera prendas y borra los datos de contacto")
    void anonymizeCancelsPendingAndErasesContact() {
        Long pendiente = orderService.createOrder(request(101L), CLIENTE).id();
        Long ajeno = orderService.createOrder(request(102L), OTRO_CLIENTE).id();

        int n = orderService.anonymizeCustomer(10L);

        assertThat(n).isEqualTo(1);
        var p = orderRepository.findById(pendiente).orElseThrow();
        assertThat(p.getEstado()).isEqualTo("CANCELADO");
        assertThat(p.getNombreDestinatario()).isEqualTo("Cliente eliminado");
        assertThat(p.getTelefono()).isEqualTo("-");
        assertThat(p.getDireccionEnvio()).doesNotContain("Calle");
        assertThat(p.getNotas()).isNull();
        assertThat(p.getTotal()).isPositive();
        verify(garmentClient).releaseReservation(101L);
        assertThat(orderRepository.findById(ajeno).orElseThrow().getNombreDestinatario()).isNotEqualTo("Cliente eliminado");
    }

    @Test
    @DisplayName("Eliminar cuenta: no se puede con un pedido pagado que no ha llegado")
    void anonymizeRefusesWithPaidOrder() {
        Long id = orderService.createOrder(request(101L), CLIENTE).id();
        orderService.payOrder(id, new PayOrderRequest("tarjeta", "aprobado"), CLIENTE);

        assertThatThrownBy(() -> orderService.anonymizeCustomer(10L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("aún no recibes");
        assertThat(orderRepository.findById(id).orElseThrow().getNombreDestinatario()).isNotEqualTo("Cliente eliminado");
    }

    private static CreateOrderRequest request(Long... garmentIds) {
        return new CreateOrderRequest(List.of(garmentIds), "Juan Pérez", "3001234567",
                "Calle 10 # 20-30", "Medellín", null);
    }

    private static GarmentStatusResponse garment(Long id, Long productId, String estadoComercial) {
        return new GarmentStatusResponse(id, productId, 1, "M", "Negro", "APROBADA", estadoComercial, "BODEGA");
    }

    /** Reloj que la prueba puede adelantar para simular que pasa el tiempo. */
    static class MutableClock extends Clock {

        private Instant instant;

        MutableClock(Instant instant) {
            this.instant = instant;
        }

        void set(Instant newInstant) {
            this.instant = newInstant;
        }

        void advance(Duration duration) {
            this.instant = instant.plus(duration);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return instant;
        }
    }
}
