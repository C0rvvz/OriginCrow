package com.origincrow.authservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class DireccionRequest {

    @NotBlank(message = "Ponle un nombre a la dirección (por ejemplo: Casa)")
    @Size(max = 40, message = "El nombre de la dirección es muy largo")
    private String alias;

    @NotBlank(message = "Escribe quién recibe")
    @Size(min = 2, max = 120, message = "El nombre de quien recibe debe tener entre 2 y 120 caracteres")
    private String destinatario;

    @NotBlank(message = "Escribe un celular de contacto")
    @Pattern(regexp = "^\\+?[0-9 ]{7,15}$", message = "El celular debe tener entre 7 y 15 números")
    private String telefono;

    @NotBlank(message = "Elige el departamento")
    @Size(max = 60)
    private String departamento;

    @NotBlank(message = "Escribe la ciudad o municipio")
    @Size(max = 80)
    private String ciudad;

    @NotBlank(message = "Escribe la dirección")
    @Size(min = 5, max = 160, message = "La dirección debe tener entre 5 y 160 caracteres")
    private String direccion;

    @Size(max = 80)
    private String detalle;

    @Size(max = 80)
    private String barrio;

    @Size(max = 200, message = "Las indicaciones pueden tener hasta 200 caracteres")
    private String indicaciones;

    private boolean predeterminada;
}
