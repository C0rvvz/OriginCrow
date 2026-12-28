package com.origincrow.salesservice.service.order;

import com.origincrow.salesservice.service.interfaces.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Cada minuto: cancela los pedidos cuya reserva venció y reintenta confirmar o liberar
 * prendas que quedaron pendientes porque garment-service no respondió.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderMaintenanceJob {

    private final OrderService orderService;

    @Scheduled(
            initialDelayString = "${origin.orders.maintenance-initial-delay-ms:30000}",
            fixedDelayString = "${origin.orders.maintenance-interval-ms:60000}"
    )
    public void run() {
        try {
            int vencidos = orderService.expireOverdueOrders();
            int reintentos = orderService.retryPendingReservations();

            if (vencidos > 0 || reintentos > 0) {
                log.info("Revisión de pedidos: {} vencidos, {} con prendas reintentadas", vencidos, reintentos);
            }
        } catch (RuntimeException exception) {
            log.error("Falló la revisión programada de pedidos", exception);
        }
    }
}
