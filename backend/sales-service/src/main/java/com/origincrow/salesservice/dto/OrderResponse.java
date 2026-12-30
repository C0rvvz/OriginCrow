package com.origincrow.salesservice.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record OrderResponse(
        Long id,
        Long customerId,
        String estado,
        BigDecimal total,
        String nombreDestinatario,
        String telefono,
        String direccionEnvio,
        String ciudad,
        String notas,
        String metodoPago,
        String referenciaPago,
        String motivoCancelacion,
        String numeroGuia,
        String transportadora,
        LocalDateTime fechaCreacion,
        LocalDateTime fechaExpiracion,
        LocalDateTime fechaPago,
        LocalDateTime fechaEnvio,
        LocalDateTime fechaEntrega,
        List<OrderItemResponse> items,
        BigDecimal subtotal,
        BigDecimal descuento,
        BigDecimal envio,
        String cupon,
        /** Segundos que quedan para pagar (solo en PENDIENTE_PAGO). Lo calcula el servidor
         *  para que la cuenta regresiva no dependa de la zona horaria del navegador. */
        Long segundosParaPagar,
        /** Pasos del envío: fecha en que se marcó cada uno (null si aún no). */
        LocalDateTime fechaRecogido,
        LocalDateTime fechaEnCamino,
        LocalDateTime fechaEnCiudad,
        LocalDateTime fechaEnReparto,
        String notaEnvio,
        /** Reclamo "no me llegó": ABIERTO, RESUELTO o null. */
        String reclamoEstado,
        String reclamoMotivo,
        LocalDateTime fechaReclamo,
        String reclamoRespuesta,
        LocalDateTime fechaReclamoResuelto,
        /** Si el cliente todavía puede avisar que no recibió el pedido. */
        boolean puedeReclamar
) {
}
