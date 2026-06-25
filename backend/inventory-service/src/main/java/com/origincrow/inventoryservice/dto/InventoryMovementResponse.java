package com.origincrow.inventoryservice.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class InventoryMovementResponse {

    private Long id;

    private Long garmentUnitId;

    private String tipoMovimiento;

    private String ubicacionOrigen;

    private String ubicacionDestino;

    private String estadoInventario;

    private Long responsableId;

    private String observacion;

    private LocalDateTime fechaMovimiento;
}