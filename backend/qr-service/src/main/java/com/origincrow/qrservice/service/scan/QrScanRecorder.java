package com.origincrow.qrservice.service.scan;

import com.origincrow.qrservice.entity.QrScanLog;
import com.origincrow.qrservice.entity.QrToken;
import com.origincrow.qrservice.repository.QrScanLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.ZoneId;

/** Guarda el historial de escaneos. Si falla, solo lo anota en el log: la ficha pública siempre responde. */
@Slf4j
@Component
@RequiredArgsConstructor
public class QrScanRecorder {

    public static final String AUTENTICA = "AUTENTICA";
    public static final String INACTIVO = "INACTIVO";
    public static final String NO_ENCONTRADO = "NO_ENCONTRADO";

    private static final int MAX_TOKEN_LENGTH = 100;

    private final QrScanLogRepository scanLogRepository;

    public void record(String tokenConsultado, QrToken qrToken, String resultado) {
        record(tokenConsultado, qrToken, resultado, null);
    }

    /** Igual que record, guardando además el cliente que escaneó con su sesión iniciada. */
    public void record(String tokenConsultado, QrToken qrToken, String resultado, Long customerId) {
        try {
            QrScanLog scan = new QrScanLog();
            scan.setTokenConsultado(truncate(tokenConsultado));
            scan.setResultado(resultado);
            scan.setFecha(LocalDateTime.now(ZoneId.systemDefault()));
            scan.setCustomerId(customerId);

            if (qrToken != null) {
                scan.setQrTokenId(qrToken.getId());
                scan.setGarmentUnitId(qrToken.getGarmentUnitId());
            }

            scanLogRepository.save(scan);
        } catch (RuntimeException exception) {
            log.warn("No se pudo registrar el escaneo del QR {}: {}", truncate(tokenConsultado), exception.getMessage());
        }
    }

    private static String truncate(String token) {
        if (token == null) {
            return "";
        }
        return token.length() <= MAX_TOKEN_LENGTH ? token : token.substring(0, MAX_TOKEN_LENGTH);
    }
}
