package com.origincrow.inventoryservice.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "inventory_movements")
public class InventoryMovement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "garment_unit_id", nullable = false)
    private Long garmentUnitId;

    @Column(name = "tipo_movimiento", nullable = false)
    private String tipoMovimiento;

    @Column(name = "ubicacion_origen")
    private String ubicacionOrigen;

    @Column(name = "ubicacion_destino", nullable = false)
    private String ubicacionDestino;

    @Column(name = "estado_inventario", nullable = false)
    private String estadoInventario;

    @Column(name = "responsable_id")
    private Long responsableId;

    private String observacion;

    @Column(name = "fecha_movimiento")
    private LocalDateTime fechaMovimiento;
}