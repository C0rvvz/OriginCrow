package com.origincrow.authservice.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class OlvideRequest {
    @NotBlank(message = "Escribe tu correo")
    @Email(message = "Escribe un correo válido")
    @Size(max = 160)
    private String correo;

    /** Respuesta de la verificación "no soy un robot" (Cloudflare Turnstile). */
    @Size(max = 2048)
    private String captcha;
}
