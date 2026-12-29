package com.origincrow.salesservice.controller;

import com.origincrow.salesservice.service.interfaces.OrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Rutas internas entre microservicios. No pasan por el API Gateway ni por nginx (no empiezan por /api),
 * y en Kubernetes solo los servicios del backend llegan aquí (NetworkPolicy).
 * auth-service la llama cuando un cliente elimina su cuenta.
 */
@RestController
@RequestMapping("/internal/clientes")
@RequiredArgsConstructor
public class ClienteInternoController {

    private final OrderService orderService;

    @PostMapping("/{customerId}/anonimizar")
    public ResponseEntity<Map<String, Object>> anonimizar(@PathVariable Long customerId) {
        int pedidos = orderService.anonymizeCustomer(customerId);
        return ResponseEntity.ok(Map.of("pedidos", pedidos));
    }
}
