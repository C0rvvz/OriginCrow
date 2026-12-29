package com.origincrow.authservice.dto;

import com.origincrow.authservice.entity.Direccion;

public record DireccionResponse(
        Long id, String alias, String destinatario, String telefono, String departamento, String ciudad,
        String direccion, String detalle, String barrio, String indicaciones, boolean predeterminada
) {
    public static DireccionResponse de(Direccion d) {
        return new DireccionResponse(d.getId(), d.getAlias(), d.getDestinatario(), d.getTelefono(), d.getDepartamento(),
                d.getCiudad(), d.getDireccion(), d.getDetalle(), d.getBarrio(), d.getIndicaciones(), d.isPredeterminada());
    }
}
