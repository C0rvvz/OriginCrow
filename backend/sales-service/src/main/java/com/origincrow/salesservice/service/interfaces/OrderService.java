package com.origincrow.salesservice.service.interfaces;

import com.origincrow.salesservice.dto.CreateOrderRequest;
import com.origincrow.salesservice.dto.OrderResponse;
import com.origincrow.salesservice.dto.PayOrderRequest;
import com.origincrow.salesservice.dto.UpdateOrderStatusRequest;
import com.origincrow.salesservice.service.order.Requester;

import java.util.List;

public interface OrderService {

    OrderResponse createOrder(CreateOrderRequest request, Requester requester);

    List<OrderResponse> getMyOrders(Requester requester);

    List<OrderResponse> getAllOrders(String estado);

    OrderResponse getOrder(Long id, Requester requester);

    OrderResponse payOrder(Long id, PayOrderRequest request, Requester requester);

    OrderResponse cancelOrder(Long id, String motivo, Requester requester);

    OrderResponse updateShippingStatus(Long id, UpdateOrderStatusRequest request);

    /** Cancela los pedidos sin pagar cuya reserva venció. Devuelve cuántos canceló. */
    int expireOverdueOrders();

    /** Reintenta confirmar o liberar prendas que quedaron pendientes porque garment-service no respondió. */
    int retryPendingReservations();
}
