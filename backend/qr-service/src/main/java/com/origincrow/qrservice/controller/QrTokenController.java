package com.origincrow.qrservice.controller;

import com.origincrow.qrservice.dto.QrTokenRequest;
import com.origincrow.qrservice.dto.QrTokenResponse;
import com.origincrow.qrservice.service.interfaces.QrTokenService;
import com.origincrow.qrservice.dto.QrAuthenticityResponse;
import com.origincrow.qrservice.dto.QrScanLogResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import org.springframework.http.MediaType;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class QrTokenController {

    private final QrTokenService qrTokenService;

    @PostMapping("/qr-tokens")
    public ResponseEntity<QrTokenResponse> generateQrToken(@Valid @RequestBody QrTokenRequest request) {
        QrTokenResponse response = qrTokenService.generateQrToken(request);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/qr-tokens")
    public ResponseEntity<List<QrTokenResponse>> getAllQrTokens() {
        List<QrTokenResponse> response = qrTokenService.getAllQrTokens();
        return ResponseEntity.ok(response);
    }

    @GetMapping("/qr-tokens/{id}")
    public ResponseEntity<QrTokenResponse> getQrTokenById(@PathVariable Long id) {
        QrTokenResponse response = qrTokenService.getQrTokenById(id);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/qr-tokens/token/{token}")
    public ResponseEntity<QrTokenResponse> getQrTokenByToken(@PathVariable String token) {
        QrTokenResponse response = qrTokenService.getQrTokenByToken(token);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/qr-tokens/garment-unit/{garmentUnitId}")
    public ResponseEntity<QrTokenResponse> getQrTokenByGarmentUnitId(@PathVariable Long garmentUnitId) {
        QrTokenResponse response = qrTokenService.getQrTokenByGarmentUnitId(garmentUnitId);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/public/qr/{token}")
    public ResponseEntity<QrTokenResponse> scanQrToken(@PathVariable String token) {
        QrTokenResponse response = qrTokenService.scanQrToken(token);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/public/qr/{token}/authenticity")
    public ResponseEntity<QrAuthenticityResponse> getPublicAuthenticity(@PathVariable String token) {
        QrAuthenticityResponse response = qrTokenService.getPublicAuthenticity(token);
        return ResponseEntity.ok(response);
    }

    /** Historial de escaneos públicos (solo personal). ?resultado=NO_ENCONTRADO muestra códigos inventados. */
    @GetMapping("/qr-scans")
    public ResponseEntity<List<QrScanLogResponse>> getScanLogs(
            @RequestParam(value = "resultado", required = false) String resultado
    ) {
        return ResponseEntity.ok(qrTokenService.getScanLogs(resultado));
    }

    @GetMapping("/qr-tokens/{id}/scans")
    public ResponseEntity<List<QrScanLogResponse>> getScanLogsByQrToken(@PathVariable Long id) {
        return ResponseEntity.ok(qrTokenService.getScanLogsByQrToken(id));
    }

    @GetMapping(value = "/qr-tokens/{token}/image", produces = MediaType.IMAGE_PNG_VALUE)
    public ResponseEntity<byte[]> generateQrImage(@PathVariable String token) {
        byte[] image = qrTokenService.generateQrImage(token);

        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_PNG)
                .body(image);
    }
}