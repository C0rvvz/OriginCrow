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
        Long segundosParaPagar
) {
}
