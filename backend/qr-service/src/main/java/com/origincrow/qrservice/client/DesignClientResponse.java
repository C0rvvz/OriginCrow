package com.origincrow.qrservice.client;

import java.time.LocalDateTime;

public record DesignClientResponse(
        Long id,
        String nombre,
        String descripcion,
        String imagenUrl,
        String colorPrincipal,
        String estado,
        LocalDateTime fechaCreacion,
        Long collectionId,
        String collectionNombre
) {
}