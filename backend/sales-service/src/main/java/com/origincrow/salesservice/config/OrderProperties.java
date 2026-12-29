package com.origincrow.salesservice.config;

import java.util.Map;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Reglas configurables de la tienda online (application.properties, prefijo origin.orders).
 *
 * @param reservationMinutes      minutos que se guardan las prendas de un pedido sin pagar
 * @param maxPendingPerCustomer   pedidos sin pagar que puede tener un cliente a la vez
 *                                (evita que alguien acapare una edición limitada)
 * @param shippingCost            valor del envío cuando no alcanza para envío gratis (pesos)
 * @param freeShippingFrom        subtotal desde el que el envío es gratis (pesos)
 * @param coupons                 códigos de descuento vigentes y su porcentaje (ej. CROW10=10)
 * @param sandboxPayments         si se aceptan pagos de prueba; se apaga al mostrar la tienda en internet
 *                                para que nadie marque prendas como vendidas sin pagar
 */
@ConfigurationProperties(prefix = "origin.orders")
public record OrderProperties(
        int reservationMinutes,
        int maxPendingPerCustomer,
        Integer shippingCost,
        Integer freeShippingFrom,
        Map<String, Integer> coupons,
        Boolean sandboxPayments
) {

    public OrderProperties {
        if (reservationMinutes <= 0) {
            reservationMinutes = 30;
        }
        if (maxPendingPerCustomer <= 0) {
            maxPendingPerCustomer = 3;
        }
        if (shippingCost == null || shippingCost < 0) {
            shippingCost = 12000;
        }
        if (freeShippingFrom == null || freeShippingFrom < 0) {
            freeShippingFrom = 250000;
        }
        coupons = coupons == null ? Map.of() : Map.copyOf(coupons);
        if (sandboxPayments == null) {
            sandboxPayments = true;
        }
    }

    /** Porcentaje del cupón (sin importar mayúsculas), o null si no existe. */
    public Integer couponPercent(String code) {
        if (code == null) {
            return null;
        }
        String normalized = code.trim().toUpperCase(java.util.Locale.ROOT);
        return coupons.entrySet().stream()
                .filter(entry -> entry.getKey().equalsIgnoreCase(normalized))
                .map(Map.Entry::getValue)
                .filter(percent -> percent != null && percent > 0 && percent <= 90)
                .findFirst()
                .orElse(null);
    }
}
