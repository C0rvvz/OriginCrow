package com.origincrow.salesservice.service.interfaces;

import com.origincrow.salesservice.dto.CreateOrderRequest;
import com.origincrow.salesservice.dto.OrderResponse;
import com.origincrow.salesservice.dto.PayOrderRequest;
import com.origincrow.salesservice.dto.TrackingStepRequest;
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

    /** El equipo marca un paso del envío (y los anteriores que falten) de un pedido ENVIADO. */
    OrderResponse markTrackingStep(Long id, TrackingStepRequest request);

    /** Solo personal: registra o corrige la transportadora y la guía. */
    OrderResponse updateShippingInfo(Long id, com.origincrow.salesservice.dto.ShippingInfoRequest request);

    /** El dueño avisa que su pedido figura ENTREGADO pero no lo recibió. */
    OrderResponse reportNotReceived(Long id, String motivo, Requester requester);

    /** El equipo responde y cierra el reclamo de "no me llegó". */
    OrderResponse resolveNotReceived(Long id, String respuesta);

    /** Cancela los pedidos sin pagar cuya reserva venció. Devuelve cuántos canceló. */
    int expireOverdueOrders();

    /** Reintenta confirmar o liberar prendas que quedaron pendientes porque garment-service no respondió. */
    int retryPendingReservations();

    /**
     * El cliente eliminó su cuenta (derecho de supresión, Ley 1581 de 2012): cancela sus pedidos sin pagar
     * y borra sus datos de contacto de todos sus pedidos. Se conservan montos, prendas y fechas porque
     * son soporte contable. Falla si tiene pedidos pagados o enviados que aún no ha recibido.
     */
    int anonymizeCustomer(Long customerId);
}
