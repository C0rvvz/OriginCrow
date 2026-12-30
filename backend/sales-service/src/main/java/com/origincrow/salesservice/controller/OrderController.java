package com.origincrow.salesservice.controller;

import com.origincrow.salesservice.dto.CancelOrderRequest;
import com.origincrow.salesservice.dto.CreateOrderRequest;
import com.origincrow.salesservice.dto.OrderResponse;
import com.origincrow.salesservice.dto.PayOrderRequest;
import com.origincrow.salesservice.dto.NotReceivedRequest;
import com.origincrow.salesservice.dto.ResolveClaimRequest;
import com.origincrow.salesservice.dto.TrackingStepRequest;
import com.origincrow.salesservice.dto.UpdateOrderStatusRequest;
import com.origincrow.salesservice.service.interfaces.OrderService;
import com.origincrow.salesservice.service.order.Requester;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Pedidos de la tienda online. El API Gateway decide qué rol entra a cada ruta
 * y envía X-User-Id / X-User-Role; aquí se valida además que el pedido sea del cliente.
 */
@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private static final String USER_ID = "X-User-Id";
    private static final String USER_ROLE = "X-User-Role";

    private static final String CAPTCHA = "X-Captcha";
    private static final String IP = "X-Real-IP";

    private final OrderService orderService;
    private final com.origincrow.salesservice.seguridad.CaptchaService captcha;

    @PostMapping
    public ResponseEntity<OrderResponse> createOrder(
            @Valid @RequestBody CreateOrderRequest request,
            @RequestHeader(value = USER_ID, required = false) Long userId,
            @RequestHeader(value = USER_ROLE, required = false) String rol,
            @RequestHeader(value = CAPTCHA, required = false) String tokenCaptcha,
            @RequestHeader(value = IP, required = false) String ip
    ) {
        // "no soy un robot" antes de apartar prendas: evita que un programa aparte todo el catálogo
        captcha.validar(tokenCaptcha, ip);
        OrderResponse response = orderService.createOrder(request, new Requester(userId, rol));
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/my")
    public ResponseEntity<List<OrderResponse>> getMyOrders(
            @RequestHeader(value = USER_ID, required = false) Long userId,
            @RequestHeader(value = USER_ROLE, required = false) String rol
    ) {
        return ResponseEntity.ok(orderService.getMyOrders(new Requester(userId, rol)));
    }

    /** Solo personal (lo controla el API Gateway). */
    @GetMapping
    public ResponseEntity<List<OrderResponse>> getAllOrders(
            @RequestParam(value = "estado", required = false) String estado
    ) {
        return ResponseEntity.ok(orderService.getAllOrders(estado));
    }

    @GetMapping("/{id}")
    public ResponseEntity<OrderResponse> getOrder(
            @PathVariable Long id,
            @RequestHeader(value = USER_ID, required = false) Long userId,
            @RequestHeader(value = USER_ROLE, required = false) String rol
    ) {
        return ResponseEntity.ok(orderService.getOrder(id, new Requester(userId, rol)));
    }

    @PostMapping("/{id}/pay")
    public ResponseEntity<OrderResponse> payOrder(
            @PathVariable Long id,
            @Valid @RequestBody PayOrderRequest request,
            @RequestHeader(value = USER_ID, required = false) Long userId,
            @RequestHeader(value = USER_ROLE, required = false) String rol,
            @RequestHeader(value = CAPTCHA, required = false) String tokenCaptcha,
            @RequestHeader(value = IP, required = false) String ip
    ) {
        captcha.validar(tokenCaptcha, ip);
        return ResponseEntity.ok(orderService.payOrder(id, request, new Requester(userId, rol)));
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<OrderResponse> cancelOrder(
            @PathVariable Long id,
            @Valid @RequestBody(required = false) CancelOrderRequest request,
            @RequestHeader(value = USER_ID, required = false) Long userId,
            @RequestHeader(value = USER_ROLE, required = false) String rol
    ) {
        String motivo = request == null ? null : request.motivo();
        return ResponseEntity.ok(orderService.cancelOrder(id, motivo, new Requester(userId, rol)));
    }

    /** Solo personal (lo controla el API Gateway): marca un paso del envío de un pedido ENVIADO. */
    @PostMapping("/{id}/tracking")
    public ResponseEntity<OrderResponse> markTrackingStep(
            @PathVariable Long id,
            @Valid @RequestBody TrackingStepRequest request
    ) {
        return ResponseEntity.ok(orderService.markTrackingStep(id, request));
    }

    /** Solo personal (lo controla el API Gateway): transportadora y número de guía del despacho. */
    @PostMapping("/{id}/shipping")
    public ResponseEntity<OrderResponse> updateShippingInfo(
            @PathVariable Long id,
            @Valid @RequestBody com.origincrow.salesservice.dto.ShippingInfoRequest request
    ) {
        return ResponseEntity.ok(orderService.updateShippingInfo(id, request));
    }

    /** El cliente avisa que su pedido figura entregado pero no le llegó. */
    @PostMapping("/{id}/not-received")
    public ResponseEntity<OrderResponse> reportNotReceived(
            @PathVariable Long id,
            @Valid @RequestBody NotReceivedRequest request,
            @RequestHeader(value = USER_ID, required = false) Long userId,
            @RequestHeader(value = USER_ROLE, required = false) String rol
    ) {
        return ResponseEntity.ok(orderService.reportNotReceived(id, request.motivo(), new Requester(userId, rol)));
    }

    /** Solo personal (lo controla el API Gateway): responde y cierra el aviso de "no me llegó". */
    @PostMapping("/{id}/not-received/resolve")
    public ResponseEntity<OrderResponse> resolveNotReceived(
            @PathVariable Long id,
            @Valid @RequestBody ResolveClaimRequest request
    ) {
        return ResponseEntity.ok(orderService.resolveNotReceived(id, request.respuesta()));
    }

    /** Solo personal (lo controla el API Gateway): ENVIADO o ENTREGADO. */
    @PatchMapping("/{id}/status")
    public ResponseEntity<OrderResponse> updateShippingStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateOrderStatusRequest request
    ) {
        return ResponseEntity.ok(orderService.updateShippingStatus(id, request));
    }
}
