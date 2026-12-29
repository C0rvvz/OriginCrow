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
import com.origincrow.qrservice.dto.QrScanLogResponse;
import com.origincrow.qrservice.entity.QrScanLog;
import com.origincrow.qrservice.repository.QrScanLogRepository;
import com.origincrow.qrservice.service.scan.QrScanRecorder;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class QrTokenServiceImpl implements QrTokenService {

    private static final String ESTADO_ACTIVO = "ACTIVO";

    private final QrTokenRepository qrTokenRepository;
    private final GarmentClient garmentClient;
    private final CatalogClient catalogClient;
    private final QrScanRecorder scanRecorder;
    private final QrScanLogRepository scanLogRepository;

    @Value("${app.public-base-url}")
    private String publicBaseUrl;

    /**
     * Ruta que se imprime en el QR después de la URL base; {token} se reemplaza por el código.
     * Con la tienda React publicada se usa /verificar/{token} (la ficha bonita);
     * por defecto apunta a la ficha JSON del API para no romper instalaciones anteriores.
     */
    private static final String RUTA_QR_POR_DEFECTO = "/api/public/qr/{token}/authenticity";

    @Value("${app.qr-verify-path:}")
    private String qrVerifyPath = "";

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
        qrToken.setUrlPublica(urlPublica(token));
        qrToken.setEstado(ESTADO_ACTIVO);
        qrToken.setFechaCreacion(now);
        qrToken.setFechaUltimoEscaneo(null);
        qrToken.setCantidadEscaneos(0);

        QrToken savedQrToken = qrTokenRepository.save(qrToken);

        return mapToResponse(savedQrToken);
    }

    @Override
    public QrAuthenticityResponse getPublicAuthenticity(String token) {
        return getAuthenticity(token, null);
    }

    @Override
    public QrAuthenticityResponse getAuthenticity(String token, Long customerId) {
        QrToken updatedQrToken = registerPublicScan(token, customerId);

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
                urlPublica(updatedQrToken.getToken()),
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
                    urlPublica(qrToken.getToken()),
                    BarcodeFormat.QR_CODE,
                    300,
                    300
            );

            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(bitMatrix, "PNG", outputStream);

            return outputStream.toByteArray();

        } catch (WriterException | IOException exception) {
            throw new BusinessException("No se pudo generar la imagen del QR", exception);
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
        return mapToResponse(registerPublicScan(token, null));
    }

    /**
     * Escaneo desde la ficha pública: valida el QR, suma el contador y deja el registro
     * en el historial, también cuando el código no existe o está inactivo.
     */
    private QrToken registerPublicScan(String token, Long customerId) {
        QrToken qrToken = qrTokenRepository.findByToken(token).orElse(null);

        if (qrToken == null) {
            recordScan(token, null, QrScanRecorder.NO_ENCONTRADO, customerId);
            throw new ResourceNotFoundException("QR no encontrado");
        }

        if (!ESTADO_ACTIVO.equals(qrToken.getEstado())) {
            recordScan(token, qrToken, QrScanRecorder.INACTIVO, customerId);
            throw new BusinessException("El QR no está activo");
        }

        int escaneos = qrToken.getCantidadEscaneos() == null ? 0 : qrToken.getCantidadEscaneos();
        qrToken.setCantidadEscaneos(escaneos + 1);
        qrToken.setFechaUltimoEscaneo(LocalDateTime.now(ZoneId.systemDefault()));

        QrToken updatedQrToken = qrTokenRepository.save(qrToken);
        recordScan(token, updatedQrToken, QrScanRecorder.AUTENTICA, customerId);

        return updatedQrToken;
    }

    private void recordScan(String token, QrToken qrToken, String resultado, Long customerId) {
        if (customerId == null) {
            scanRecorder.record(token, qrToken, resultado);
        } else {
            scanRecorder.record(token, qrToken, resultado, customerId);
        }
    }

    @Override
    public List<QrScanLogResponse> getScanLogs(String resultado) {
        List<QrScanLog> scans;

        if (resultado == null || resultado.isBlank()) {
            scans = scanLogRepository.findTop200ByOrderByFechaDescIdDesc();
        } else {
            String filtro = resultado.trim().toUpperCase(Locale.ROOT);

            if (!Set.of(QrScanRecorder.AUTENTICA, QrScanRecorder.INACTIVO, QrScanRecorder.NO_ENCONTRADO)
                    .contains(filtro)) {
                throw new BusinessException("Resultado no válido: " + filtro
                        + ". Usa AUTENTICA, INACTIVO o NO_ENCONTRADO");
            }

            scans = scanLogRepository.findTop200ByResultadoOrderByFechaDescIdDesc(filtro);
        }

        return scans.stream().map(this::mapScan).toList();
    }

    @Override
    public List<QrScanLogResponse> getScanLogsByQrToken(Long qrTokenId) {
        if (!qrTokenRepository.existsById(qrTokenId)) {
            throw new ResourceNotFoundException("QR no encontrado");
        }

        return scanLogRepository.findByQrTokenIdOrderByFechaDescIdDesc(qrTokenId)
                .stream()
                .map(this::mapScan)
                .toList();
    }

    private QrScanLogResponse mapScan(QrScanLog scan) {
        return new QrScanLogResponse(
                scan.getId(),
                scan.getQrTokenId(),
                scan.getGarmentUnitId(),
                scan.getTokenConsultado(),
                scan.getResultado(),
                scan.getFecha()
        );
    }

    /**
     * Dirección que abre el QR. Se arma con la URL pública de ahora (no con la guardada al crearlo),
     * así los QR que aún no se imprimen siguen sirviendo si cambia el túnel o llega el dominio definitivo.
     */
    private String urlPublica(String token) {
        String base = publicBaseUrl == null ? "" : publicBaseUrl.trim().replaceAll("/+$", "");
        return base + rutaQr().replace("{token}", token);
    }

    /** Ruta configurada para el QR; si está vacía o no tiene {token}, la ficha JSON del API. */
    private String rutaQr() {
        if (qrVerifyPath == null || qrVerifyPath.isBlank() || !qrVerifyPath.contains("{token}")) {
            return RUTA_QR_POR_DEFECTO;
        }
        return qrVerifyPath.trim();
    }

    private String generateUniqueToken(Long garmentUnitId) {
        String token;

        do {
            String randomCode = UUID.randomUUID()
                    .toString()
                    .substring(0, 4)
                    .toUpperCase(java.util.Locale.ROOT);

            token = "OC-2026-" + String.format("%04d", garmentUnitId) + "-" + randomCode;

        } while (qrTokenRepository.existsByToken(token));

        return token;
    }

    private QrTokenResponse mapToResponse(QrToken qrToken) {
        return new QrTokenResponse(
                qrToken.getId(),
                qrToken.getGarmentUnitId(),
                qrToken.getToken(),
                urlPublica(qrToken.getToken()),
                qrToken.getEstado(),
                qrToken.getFechaCreacion(),
                qrToken.getFechaUltimoEscaneo(),
                qrToken.getCantidadEscaneos()
        );
    }
}