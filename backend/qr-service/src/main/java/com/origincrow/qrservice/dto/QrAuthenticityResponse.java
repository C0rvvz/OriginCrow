package com.origincrow.qrservice.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record QrAuthenticityResponse(
        String autenticidad,
        String mensaje,

        Long qrId,
        String token,
        String urlPublica,
        String estadoQr,
        Integer cantidadEscaneos,
        LocalDateTime fechaCreacionQr,
        LocalDateTime fechaUltimoEscaneo,

        Long garmentUnitId,
        Long productId,
        Long collectionId,
        Long designId,
        Long productionBatchId,
        Integer numeroEdicion,
        String talla,
        String color,
        String estadoProduccion,
        String estadoComercial,
        String ubicacionActual,

        String productoNombre,
        String productoCategoria,
        BigDecimal productoPrecio,
        Integer productoLimiteUnidades,

        String coleccionNombre,

        String disenoNombre,
        String disenoImagenUrl,
        String disenoColorPrincipal
) {
}