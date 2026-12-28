package com.origincrow.salesservice.entity;

import java.util.Set;

/**
 * Estados de un pedido online y de cada prenda dentro de él.
 *
 * Pedido:  PENDIENTE_PAGO -> PAGADO -> ENVIADO -> ENTREGADO
 *          PENDIENTE_PAGO -> CANCELADO (pago rechazado, cancelado por el cliente o reserva vencida)
 *
 * Prenda del pedido (estadoReserva):
 *          RESERVADA -> VENDIDA      (el pedido se pagó)
 *          RESERVADA -> LIBERADA     (el pedido se canceló; la prenda vuelve a estar disponible)
 *          REVISAR                   (garment-service rechazó el cambio; lo revisa un administrador)
 *
 * Una prenda que sigue RESERVADA en un pedido PAGADO o CANCELADO significa que garment-service
 * no respondió; la tarea programada lo vuelve a intentar.
 */
public final class OrderStates {

    public static final String PENDIENTE_PAGO = "PENDIENTE_PAGO";
    public static final String PAGADO = "PAGADO";
    public static final String ENVIADO = "ENVIADO";
    public static final String ENTREGADO = "ENTREGADO";
    public static final String CANCELADO = "CANCELADO";

    public static final Set<String> ALL = Set.of(PENDIENTE_PAGO, PAGADO, ENVIADO, ENTREGADO, CANCELADO);

    public static final String ITEM_RESERVADA = "RESERVADA";
    public static final String ITEM_VENDIDA = "VENDIDA";
    public static final String ITEM_LIBERADA = "LIBERADA";
    public static final String ITEM_REVISAR = "REVISAR";

    private OrderStates() {
    }
}
