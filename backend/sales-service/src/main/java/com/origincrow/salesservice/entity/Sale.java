package com.origincrow.salesservice.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "sales")
public class Sale {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "garment_unit_id", nullable = false)
    private Long garmentUnitId;

    @Column(name = "customer_id")
    private Long customerId;

    @Column(name = "canal_venta", nullable = false)
    private String canalVenta;

    @Column(name = "metodo_pago", nullable = false)
    private String metodoPago;

    @Column(name = "estado_pago", nullable = false)
    private String estadoPago;

    @Column(nullable = false)
    private BigDecimal total;

    @Column(name = "fecha_venta")
    private LocalDateTime fechaVenta;

    private String observacion;

    /** Empleado que registró la venta (lo envía el API Gateway). */
    @Column(name = "vendedor_id")
    private Long vendedorId;
}