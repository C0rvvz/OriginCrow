package com.origincrow.garmentservice.dto;

import java.util.List;

/**
 * Stock que ve cualquier visitante de la tienda: cuántas prendas quedan por producto y talla,
 * y cuáles son, para que el carrito pueda pedir una en concreto.
 * No incluye lotes, ubicaciones internas ni estados de producción.
 */
public record PublicStockResponse(
        Long productId,
        int disponibles,
        List<Talla> tallas
) {

    public record Talla(String talla, int disponibles, List<Unidad> unidades) {
    }

    /** Una prenda única: su id (para el pedido) y su número de edición (para mostrarlo). */
    public record Unidad(Long id, Integer numeroEdicion) {
    }
}
