package com.origincrow.authservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Token que entrega Google (ID token) o Facebook (access token) en el navegador. */
@Getter
@Setter
@NoArgsConstructor
public class SocialLoginRequest {

    @NotBlank(message = "Falta el token del proveedor")
    @Size(max = 8192, message = "Token demasiado largo")
    private String token;
}
