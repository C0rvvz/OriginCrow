package com.origincrow.salesservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class SaleRequest {

    @NotNull(message = "La prenda es obligatoria")
    private Long garmentUnitId;

    private Long customerId;

    @NotBlank(message = "El canal de venta es obligatorio")
    private String canalVenta;

    @NotBlank(message = "El método de pago es obligatorio")
    private String metodoPago;

    @NotBlank(message = "El estado del pago es obligatorio")
    private String estadoPago;

    @NotNull(message = "El total es obligatorio")
    private BigDecimal total;

    private String observacion;

    /**
     * Lo llena el controlador con el usuario autenticado (X-User-Id del API Gateway).
     * Cualquier valor que envíe el cliente se reemplaza.
     */
    private Long vendedorId;
}