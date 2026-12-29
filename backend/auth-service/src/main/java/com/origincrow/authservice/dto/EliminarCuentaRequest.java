package com.origincrow.authservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class EliminarCuentaRequest {

    /** Contraseña actual; si la cuenta se creó con Google o Facebook, el correo de la cuenta. */
    @NotBlank(message = "Confirma con tu contraseña")
    @Size(max = 120)
    private String confirmacion;

    /** Debe decir ELIMINAR. */
    @NotBlank(message = "Escribe ELIMINAR para confirmar")
    @Size(max = 20)
    private String palabra;

    @Size(max = 200, message = "El motivo puede tener hasta 200 caracteres")
    private String motivo;
}
