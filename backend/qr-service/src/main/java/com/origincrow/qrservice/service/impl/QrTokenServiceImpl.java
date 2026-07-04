package com.origincrow.qrservice.service.impl;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.origincrow.qrservice.client.GarmentClient;
import com.origincrow.qrservice.dto.QrTokenRequest;
import com.origincrow.qrservice.dto.QrTokenResponse;
import com.origincrow.qrservice.entity.QrToken;
import com.origincrow.qrservice.exception.BusinessException;
import com.origincrow.qrservice.exception.ResourceNotFoundException;
import com.origincrow.qrservice.repository.QrTokenRepository;
import com.origincrow.qrservice.service.interfaces.QrTokenService;
import com.origincrow.qrservice.client.CatalogClient;
import com.origincrow.qrservice.client.DesignClientResponse;
import com.origincrow.qrservice.client.GarmentUnitClientResponse;
import com.origincrow.qrservice.client.ProductClientResponse;
import com.origincrow.qrservice.dto.QrAuthenticityResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class QrTokenServiceImpl implements QrTokenService {

    private static final String ESTADO_ACTIVO = "ACTIVO";

    private final QrTokenRepository qrTokenRepository;
    private final GarmentClient garmentClient;
    private final CatalogClient catalogClient;

    @Value("${app.public-base-url}")
    private String publicBaseUrl;

    @Override
    public QrTokenResponse generateQrToken(QrTokenRequest request) {
        if (request.getGarmentUnitId() == null) {
            throw new BusinessException("La prenda es obligatoria");
        }

        garmentClient.getGarmentUnitById(request.getGarmentUnitId());

        if (qrTokenRepository.findByGarmentUnitId(request.getGarmentUnitId()).isPresent()) {
            throw new BusinessException("La prenda ya tiene un código QR asignado");
        }

        String token = generateUniqueToken(request.getGarmentUnitId());
        LocalDateTime now = LocalDateTime.now(ZoneId.systemDefault());

        QrToken qrToken = new QrToken();
        qrToken.setGarmentUnitId(request.getGarmentUnitId());
        qrToken.setToken(token);
        qrToken.setUrlPublica(publicBaseUrl + "/api/public/qr/" + token + "/authenticity");
        qrToken.setEstado(ESTADO_ACTIVO);
        qrToken.setFechaCreacion(now);
        qrToken.setFechaUltimoEscaneo(null);
        qrToken.setCantidadEscaneos(0);

        QrToken savedQrToken = qrTokenRepository.save(qrToken);

        return mapToResponse(savedQrToken);
    }

    @Override
    public QrAuthenticityResponse getPublicAuthenticity(String token) {
        QrToken qrToken = qrTokenRepository.findByToken(token)
                .orElseThrow(() -> new ResourceNotFoundException("QR no encontrado"));

        if (!ESTADO_ACTIVO.equals(qrToken.getEstado())) {
            throw new BusinessException("El QR no está activo");
        }

        qrToken.setCantidadEscaneos(qrToken.getCantidadEscaneos() + 1);
        qrToken.setFechaUltimoEscaneo(LocalDateTime.now(ZoneId.systemDefault()));

        QrToken updatedQrToken = qrTokenRepository.save(qrToken);

        GarmentUnitClientResponse garmentUnit =
                garmentClient.getGarmentUnitById(updatedQrToken.getGarmentUnitId());

        ProductClientResponse product =
                catalogClient.getProduct(garmentUnit.productId());

        DesignClientResponse design =
                catalogClient.getDesign(garmentUnit.designId());

        return new QrAuthenticityResponse(
                "AUTENTICA",
                "Prenda auténtica verificada por Origin Crow",

                updatedQrToken.getId(),
                updatedQrToken.getToken(),
                updatedQrToken.getUrlPublica(),
                updatedQrToken.getEstado(),
                updatedQrToken.getCantidadEscaneos(),
                updatedQrToken.getFechaCreacion(),
                updatedQrToken.getFechaUltimoEscaneo(),

                garmentUnit.id(),
                garmentUnit.productId(),
                garmentUnit.collectionId(),
                garmentUnit.designId(),
                garmentUnit.productionBatchId(),
                garmentUnit.numeroEdicion(),
                garmentUnit.talla(),
                garmentUnit.color(),
                garmentUnit.estadoProduccion(),
                garmentUnit.estadoComercial(),
                garmentUnit.ubicacionActual(),

                product.nombre(),
                product.categoria(),
                product.precio(),
                product.limiteUnidades(),

                product.collectionNombre(),

                design.nombre(),
                design.imagenUrl(),
                design.colorPrincipal()
        );
    }

    @Override
    public byte[] generateQrImage(String token) {
        QrToken qrToken = qrTokenRepository.findByToken(token)
                .orElseThrow(() -> new ResourceNotFoundException("QR no encontrado"));

        try {
            QRCodeWriter qrCodeWriter = new QRCodeWriter();

            BitMatrix bitMatrix = qrCodeWriter.encode(
                    qrToken.getUrlPublica(),
                    BarcodeFormat.QR_CODE,
                    300,
                    300
            );

            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(bitMatrix, "PNG", outputStream);

            return outputStream.toByteArray();

        } catch (WriterException | IOException exception) {
            throw new BusinessException("No se pudo generar la imagen del QR");
        }
    }

    @Override
    public List<QrTokenResponse> getAllQrTokens() {
        return qrTokenRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    public QrTokenResponse getQrTokenById(Long id) {
        QrToken qrToken = qrTokenRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("QR no encontrado"));

        return mapToResponse(qrToken);
    }

    @Override
    public QrTokenResponse getQrTokenByToken(String token) {
        QrToken qrToken = qrTokenRepository.findByToken(token)
                .orElseThrow(() -> new ResourceNotFoundException("QR no encontrado"));

        return mapToResponse(qrToken);
    }

    @Override
    public QrTokenResponse getQrTokenByGarmentUnitId(Long garmentUnitId) {
        QrToken qrToken = qrTokenRepository.findByGarmentUnitId(garmentUnitId)
                .orElseThrow(() -> new ResourceNotFoundException("La prenda no tiene QR generado"));

        return mapToResponse(qrToken);
    }

    @Override
    public QrTokenResponse scanQrToken(String token) {
        QrToken qrToken = qrTokenRepository.findByToken(token)
                .orElseThrow(() -> new ResourceNotFoundException("QR no encontrado"));

        if (!ESTADO_ACTIVO.equals(qrToken.getEstado())) {
            throw new BusinessException("El QR no está activo");
        }

        qrToken.setCantidadEscaneos(qrToken.getCantidadEscaneos() + 1);
        qrToken.setFechaUltimoEscaneo(LocalDateTime.now(ZoneId.systemDefault()));

        QrToken updatedQrToken = qrTokenRepository.save(qrToken);

        return mapToResponse(updatedQrToken);
    }

    private String generateUniqueToken(Long garmentUnitId) {
        String token;

        do {
            String randomCode = UUID.randomUUID()
                    .toString()
                    .substring(0, 4)
                    .toUpperCase();

            token = "OC-2026-" + String.format("%04d", garmentUnitId) + "-" + randomCode;

        } while (qrTokenRepository.existsByToken(token));

        return token;
    }

    private QrTokenResponse mapToResponse(QrToken qrToken) {
        return new QrTokenResponse(
                qrToken.getId(),
                qrToken.getGarmentUnitId(),
                qrToken.getToken(),
                qrToken.getUrlPublica(),
                qrToken.getEstado(),
                qrToken.getFechaCreacion(),
                qrToken.getFechaUltimoEscaneo(),
                qrToken.getCantidadEscaneos()
        );
    }
}