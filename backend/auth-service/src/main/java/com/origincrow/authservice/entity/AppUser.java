package com.origincrow.authservice.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "users")
public class AppUser {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String nombre;

    @Column(unique = true, nullable = false)
    private String correo;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Column(name = "fecha_nacimiento")
    private LocalDate fechaNacimiento;

    private String ubicacion;

    @Column(name = "foto_perfil")
    private String fotoPerfil;

    @Column(name = "fecha_registro")
    private LocalDateTime fechaRegistro;

    private String estado;

    /** Cuándo cambió la contraseña por última vez: las sesiones abiertas antes dejan de servir. */
    @Column(name = "password_cambiada")
    private LocalDateTime passwordCambiada;

    /** Los tokens emitidos antes de esta fecha ya no sirven (cambio de clave, sesión única del equipo o cierre forzado). */
    @Column(name = "sesiones_desde")
    private LocalDateTime sesionesDesde;

    /** false: se registró y aún no abre el enlace del correo. null: cuenta anterior a la verificación o creada por el equipo (cuenta como verificada). */
    // ---------- Perfil del cliente ----------
    @Column(length = 30)
    private String telefono;

    /** CC, CE, TI, PP o NIT: solo para la factura electrónica; es opcional. */
    @Column(name = "tipo_documento", length = 5)
    private String tipoDocumento;

    @Column(name = "numero_documento", length = 20)
    private String numeroDocumento;

    @Column(name = "talla_superior", length = 5)
    private String tallaSuperior;

    @Column(name = "talla_inferior", length = 5)
    private String tallaInferior;

    /** Talla de gorras y buckets: S/M (56-57 cm) o L/XL (58-60 cm). */
    @Column(name = "talla_gorra", length = 8)
    private String tallaGorra;

    /** Tipo de gorra que prefiere: AJUSTABLE (con correa o broche) o CERRADA (talla fija). */
    @Column(name = "ajuste_gorra", length = 10)
    private String ajusteGorra;

    /** Autorización para recibir novedades (Ley 1581: debe ser expresa; por defecto no). */
    @Column(name = "novedades_correo")
    private Boolean novedadesCorreo;

    @Column(name = "novedades_whatsapp")
    private Boolean novedadesWhatsapp;

    /** false = la cuenta se creó con Google o Facebook y la persona no conoce su contraseña (null = sí la conoce). */
    @Column(name = "clave_local")
    private Boolean claveLocal;

    @Column(name = "eliminada")
    private LocalDateTime eliminada;

    @Column(name = "correo_verificado")
    private Boolean correoVerificado;
}