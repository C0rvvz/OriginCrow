package com.origincrow.garmentservice.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class GarmentUnitRequest {

    @NotNull(message = "El producto es obligatorio")
    private Long productId;

    @NotNull(message = "La colección es obligatoria")
    private Long collectionId;

    private Long productionBatchId;

    @NotNull(message = "El diseño es obligatorio")
    private Long designId;

    @NotNull(message = "El número de edición es obligatorio")
    private Integer numeroEdicion;

    private String talla;

    private String color;

    @NotNull(message = "La ubicación actual es obligatoria")
    private String ubicacionActual;
}