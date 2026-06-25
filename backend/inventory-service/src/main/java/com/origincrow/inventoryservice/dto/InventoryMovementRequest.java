package com.origincrow.inventoryservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class InventoryMovementRequest {

    @NotNull(message = "La prenda es obligatoria")
    private Long garmentUnitId;

    @NotBlank(message = "El tipo de movimiento es obligatorio")
    private String tipoMovimiento;

    private String ubicacionOrigen;

    @NotBlank(message = "La ubicación destino es obligatoria")
    private String ubicacionDestino;

    @NotBlank(message = "El estado de inventario es obligatorio")
    private String estadoInventario;

    private Long responsableId;

    private String observacion;
}