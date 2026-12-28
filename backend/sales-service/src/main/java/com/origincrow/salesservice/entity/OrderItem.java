package com.origincrow.salesservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * Una prenda única dentro de un pedido. Guarda una copia del nombre y del precio del
 * momento de la compra, para que cambiar el catálogo después no altere pedidos viejos.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "order_items")
public class OrderItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private CustomerOrder order;

    @Column(name = "garment_unit_id", nullable = false)
    private Long garmentUnitId;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(name = "nombre_producto", nullable = false)
    private String nombreProducto;

    @Column(length = 20)
    private String talla;

    @Column(length = 40)
    private String color;

    @Column(name = "numero_edicion")
    private Integer numeroEdicion;

    @Column(name = "precio_unitario", nullable = false, precision = 12, scale = 2)
    private BigDecimal precioUnitario;

    @Column(name = "estado_reserva", nullable = false, length = 20)
    private String estadoReserva;
}
