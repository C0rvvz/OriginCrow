package com.origincrow.qrservice.dto;

import java.time.LocalDateTime;

/** Una prenda del perfil del cliente, con lo necesario para mostrarla en "mis prendas". */
public record MyGarmentResponse(
        Long id,
        Long garmentUnitId,
        String token,
        LocalDateTime fechaVinculacion,
        Integer numeroEdicion,
        Integer limiteUnidades,
        String talla,
        String color,
        Long productId,
        String productoNombre,
        String productoSlug,
        String productoMedia,
        String coleccionNombre,
        String disenoNombre
) {
}
