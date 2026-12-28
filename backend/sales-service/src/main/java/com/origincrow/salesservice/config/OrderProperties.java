package com.origincrow.salesservice.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Reglas configurables de la tienda online (application.properties, prefijo origin.orders).
 *
 * @param reservationMinutes      minutos que se guardan las prendas de un pedido sin pagar
 * @param maxPendingPerCustomer   pedidos sin pagar que puede tener un cliente a la vez
 *                                (evita que alguien acapare una edición limitada)
 */
@ConfigurationProperties(prefix = "origin.orders")
public record OrderProperties(
        int reservationMinutes,
        int maxPendingPerCustomer
) {

    public OrderProperties {
        if (reservationMinutes <= 0) {
            reservationMinutes = 30;
        }
        if (maxPendingPerCustomer <= 0) {
            maxPendingPerCustomer = 3;
        }
    }
}
