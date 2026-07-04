package com.origincrow.qrservice.service.interfaces;

import com.origincrow.qrservice.dto.QrTokenRequest;
import com.origincrow.qrservice.dto.QrTokenResponse;
import com.origincrow.qrservice.dto.QrAuthenticityResponse;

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
}