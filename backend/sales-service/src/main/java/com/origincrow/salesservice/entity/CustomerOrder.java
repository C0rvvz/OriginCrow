package com.origincrow.salesservice.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Pedido de la tienda online. Se llama CustomerOrder porque "Order" choca con palabras reservadas de SQL. */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "orders")
public class CustomerOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Usuario cliente dueño del pedido (lo envía el API Gateway en X-User-Id). */
    @Column(name = "customer_id", nullable = false)
    private Long customerId;

    @Column(nullable = false, length = 30)
    private String estado;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal total;

    /** Suma de las prendas antes de descuento y envío. */
    @Column(precision = 12, scale = 2)
    private BigDecimal subtotal;

    /** Descuento del cupón (0 si no hay cupón). */
    @Column(precision = 12, scale = 2)
    private BigDecimal descuento;

    /** Valor del envío (0 si es gratis). */
    @Column(precision = 12, scale = 2)
    private BigDecimal envio;

    @Column(length = 30)
    private String cupon;

    @Column(name = "nombre_destinatario", nullable = false, length = 120)
    private String nombreDestinatario;

    @Column(nullable = false, length = 30)
    private String telefono;

    @Column(name = "direccion_envio", nullable = false)
    private String direccionEnvio;

    @Column(nullable = false, length = 80)
    private String ciudad;

    @Column(length = 500)
    private String notas;

    @Column(name = "metodo_pago", length = 30)
    private String metodoPago;

    /** Referencia que devuelve la pasarela de pago (en sandbox empieza por SANDBOX-). */
    @Column(name = "referencia_pago", length = 60)
    private String referenciaPago;

    @Column(name = "motivo_cancelacion")
    private String motivoCancelacion;

    @Column(name = "numero_guia", length = 60)
    private String numeroGuia;

    /** Código de la transportadora (ver OrderStates.TRANSPORTADORAS). */
    @Column(name = "transportadora", length = 20)
    private String transportadora;

    @Column(name = "fecha_creacion", nullable = false)
    private LocalDateTime fechaCreacion;

    /** Hasta cuándo se mantienen reservadas las prendas si no se paga. */
    @Column(name = "fecha_expiracion", nullable = false)
    private LocalDateTime fechaExpiracion;

    @Column(name = "fecha_pago")
    private LocalDateTime fechaPago;

    @Column(name = "fecha_envio")
    private LocalDateTime fechaEnvio;

    @Column(name = "fecha_entrega")
    private LocalDateTime fechaEntrega;

    @Column(name = "fecha_actualizacion")
    private LocalDateTime fechaActualizacion;

    // ---- seguimiento del envío: pasos que marca el equipo mientras el pedido está ENVIADO ----
    @Column(name = "fecha_recogido")
    private LocalDateTime fechaRecogido;

    @Column(name = "fecha_en_camino")
    private LocalDateTime fechaEnCamino;

    @Column(name = "fecha_en_ciudad")
    private LocalDateTime fechaEnCiudad;

    @Column(name = "fecha_en_reparto")
    private LocalDateTime fechaEnReparto;

    /** Nota opcional del último paso (por ejemplo, "Llega mañana en la tarde"). */
    @Column(name = "nota_envio", length = 200)
    private String notaEnvio;

    // ---- reclamo "no me llegó": el pedido figura ENTREGADO pero el cliente dice que no lo recibió ----
    /** ABIERTO mientras el equipo lo revisa; RESUELTO cuando responde. */
    @Column(name = "reclamo_estado", length = 12)
    private String reclamoEstado;

    @Column(name = "reclamo_motivo", length = 500)
    private String reclamoMotivo;

    @Column(name = "fecha_reclamo")
    private LocalDateTime fechaReclamo;

    @Column(name = "reclamo_respuesta", length = 500)
    private String reclamoRespuesta;

    @Column(name = "fecha_reclamo_resuelto")
    private LocalDateTime fechaReclamoResuelto;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @OrderBy("id ASC")
    private List<OrderItem> items = new ArrayList<>();

    public void addItem(OrderItem item) {
        item.setOrder(this);
        items.add(item);
    }
}
