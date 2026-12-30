package com.origincrow.authservice.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record PerfilResponse(
        Long id,
        String nombre,
        String correo,
        String rol,
        String telefono,
        LocalDate fechaNacimiento,
        String tipoDocumento,
        String numeroDocumento,
        String tallaSuperior,
        String tallaInferior,
        String tallaGorra,
        String ajusteGorra,
        boolean novedadesCorreo,
        boolean novedadesWhatsapp,
        String fotoPerfil,
        LocalDateTime fechaRegistro,
        boolean claveLocal
) {
}
