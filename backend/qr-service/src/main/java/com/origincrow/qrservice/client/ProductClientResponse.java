package com.origincrow.qrservice.client;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ProductClientResponse(
        Long id,
        String nombre,
        String descripcion,
        String categoria,
        BigDecimal precio,
        String estado,
        LocalDateTime fechaCreacion,
        Long collectionId,
        String collectionNombre,
        Long designId,
        String designNombre,
        Integer limiteUnidades,
        String slug,
        String media
) {
}