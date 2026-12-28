package com.origincrow.qrservice.service.interfaces;

import com.origincrow.qrservice.dto.QrTokenRequest;
import com.origincrow.qrservice.dto.QrTokenResponse;
import com.origincrow.qrservice.dto.QrAuthenticityResponse;
import com.origincrow.qrservice.dto.QrScanLogResponse;

import java.util.List;

public interface QrTokenService {

    QrTokenResponse generateQrToken(QrTokenRequest request);

    List<QrTokenResponse> getAllQrTokens();

    QrTokenResponse getQrTokenById(Long id);

    QrTokenResponse getQrTokenByToken(String token);

    QrTokenResponse getQrTokenByGarmentUnitId(Long garmentUnitId);

    QrTokenResponse scanQrToken(String token);

    QrAuthenticityResponse getPublicAuthenticity(String token);

    byte[] generateQrImage(String token);

    /** Últimos 200 escaneos públicos, opcionalmente filtrados por resultado. */
    List<QrScanLogResponse> getScanLogs(String resultado);

    /** Historial completo de escaneos de un QR. */
    List<QrScanLogResponse> getScanLogsByQrToken(Long qrTokenId);
}
