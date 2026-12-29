package com.origincrow.authservice.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Corregir el correo de una cuenta que aún no lo confirma (pide la contraseña para que nadie más lo cambie). */
@Getter
@Setter
@NoArgsConstructor
public class CambiarCorreoRequest {

    @Email(message = "El correo no tiene un formato válido")
    @NotBlank(message = "El correo es obligatorio")
    @Size(max = 120)
    private String correo;

    @NotBlank(message = "Escribe tu contraseña")
    @Size(max = 72)
    private String password;

    @Email(message = "El correo nuevo no tiene un formato válido")
    @NotBlank(message = "Escribe el correo nuevo")
    @Size(max = 120)
    private String correoNuevo;

    @Size(max = 2048)
    private String captcha;
}
