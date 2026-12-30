package com.origincrow.authservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

/** Datos que el cliente puede editar en "Mis datos". El correo se cambia aparte (pide confirmarlo). */
@Getter
@Setter
@NoArgsConstructor
public class PerfilRequest {

    @NotBlank(message = "Escribe tu nombre")
    @Size(min = 2, max = 80, message = "El nombre debe tener entre 2 y 80 caracteres")
    @Pattern(regexp = "^[\\p{L} .'-]+$", message = "El nombre solo puede tener letras, espacios, puntos y guiones")
    private String nombre;

    @Pattern(regexp = "^$|^\\+?[0-9 ]{7,15}$", message = "El celular debe tener entre 7 y 15 números")
    private String telefono;

    @Past(message = "La fecha de nacimiento debe ser una fecha pasada")
    private LocalDate fechaNacimiento;

    @Pattern(regexp = "^$|^(CC|CE|TI|PP|NIT)$", message = "Tipo de documento no válido")
    private String tipoDocumento;

    @Pattern(regexp = "^$|^[0-9A-Za-z-]{4,20}$", message = "El número de documento debe tener entre 4 y 20 letras o números")
    private String numeroDocumento;

    @Pattern(regexp = "^$|^(XS|S|M|L|XL|XXL)$", message = "Talla superior no válida")
    private String tallaSuperior;

    @Pattern(regexp = "^$|^(28|30|32|34|36|38|40)$", message = "Talla inferior no válida")
    private String tallaInferior;

    @Pattern(regexp = "^$|^(S/M|L/XL)$", message = "Talla de gorra no válida")
    private String tallaGorra;

    @Pattern(regexp = "^$|^(AJUSTABLE|CERRADA)$", message = "Tipo de gorra no válido")
    private String ajusteGorra;

    private Boolean novedadesCorreo;

    private Boolean novedadesWhatsapp;
}
