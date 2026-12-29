package com.origincrow.catalogservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class DesignRequest {

    @NotBlank(message = "El nombre del diseño es obligatorio")
    private String nombre;

    private String descripcion;

    private String imagenUrl;

    private String colorPrincipal;

    @NotNull(message = "La colección es obligatoria")
    private Long collectionId;

    // ---------- Estudio de diseño (opcionales) ----------

    @Pattern(regexp = "^(oversize|regular|crop)?$", message = "La prenda debe ser oversize, regular o crop")
    private String prenda;

    /** Estado al crear desde el estudio (BORRADOR). Si no viene, queda ACTIVO como antes. */
    @Pattern(regexp = "^(BORRADOR|EN_REVISION|APROBADO|ACTIVO|ARCHIVADO)?$", message = "Estado de diseño no válido")
    private String estado;

    @Size(max = 2_000_000, message = "El diseño es demasiado grande")
    private String datos;

    public DesignRequest(String nombre, String descripcion, String imagenUrl, String colorPrincipal, Long collectionId) {
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.imagenUrl = imagenUrl;
        this.colorPrincipal = colorPrincipal;
        this.collectionId = collectionId;
    }
}