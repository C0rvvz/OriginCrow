package com.origincrow.qrservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Registro de cada escaneo público de un QR. Sirve para detectar copias: un QR auténtico
 * escaneado muchas veces, o muchos códigos inventados (NO_ENCONTRADO), son señales de falsificación.
 * Un escaneo anónimo no guarda datos de quien escanea; si el cliente verificó la prenda con
 * su sesión iniciada, se guarda su id para mostrarle "mis prendas escaneadas".
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "qr_scan_logs", indexes = {
        @Index(name = "idx_qr_scan_logs_qr_token", columnList = "qr_token_id"),
        @Index(name = "idx_qr_scan_logs_fecha", columnList = "fecha"),
        @Index(name = "idx_qr_scan_logs_customer", columnList = "customer_id")
})
public class QrScanLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** QR encontrado; vacío si el código escaneado no existe. */
    @Column(name = "qr_token_id")
    private Long qrTokenId;

    @Column(name = "garment_unit_id")
    private Long garmentUnitId;

    /** Código tal como llegó en la URL (recortado a 100 caracteres). */
    @Column(name = "token_consultado", nullable = false, length = 100)
    private String tokenConsultado;

    /** AUTENTICA, INACTIVO o NO_ENCONTRADO. */
    @Column(nullable = false, length = 20)
    private String resultado;

    @Column(nullable = false)
    private LocalDateTime fecha;

    /** Cliente que escaneó con su sesión iniciada; vacío en los escaneos anónimos. */
    @Column(name = "customer_id")
    private Long customerId;
}
