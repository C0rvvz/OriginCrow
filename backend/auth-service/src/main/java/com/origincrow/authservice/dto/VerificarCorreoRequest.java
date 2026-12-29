package com.origincrow.authservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class VerificarCorreoRequest {

    @NotBlank(message = "Falta el enlace de verificación")
    @Size(max = 200)
    private String token;
}
