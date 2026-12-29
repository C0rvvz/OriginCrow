package com.origincrow.qrservice.service.impl;

import com.origincrow.qrservice.client.GarmentClient;
import com.origincrow.qrservice.client.GarmentUnitClientResponse;
import com.origincrow.qrservice.dto.QrTokenRequest;
import com.origincrow.qrservice.dto.QrTokenResponse;
import com.origincrow.qrservice.entity.QrToken;
import com.origincrow.qrservice.exception.BusinessException;
import com.origincrow.qrservice.exception.ResourceNotFoundException;
import com.origincrow.qrservice.repository.QrTokenRepository;
import com.origincrow.qrservice.client.CatalogClient;
import com.origincrow.qrservice.client.DesignClientResponse;
import com.origincrow.qrservice.client.ProductClientResponse;
import com.origincrow.qrservice.dto.QrAuthenticityResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import com.origincrow.qrservice.entity.QrScanLog;
import com.origincrow.qrservice.repository.QrScanLogRepository;
import com.origincrow.qrservice.service.scan.QrScanRecorder;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class QrTokenServiceImplTest {

    @Mock
    private QrTokenRepository qrTokenRepository;

    @Mock
    private GarmentClient garmentClient;

    @Mock
    private CatalogClient catalogClient;

    @Mock
    private QrScanRecorder scanRecorder;

    @Mock
    private QrScanLogRepository scanLogRepository;

    @InjectMocks
    private QrTokenServiceImpl qrTokenService;

    @Test
    @DisplayName("Debe generar un QR token correctamente")
    void generateQrTokenShouldCreateTokenCorrectly() {
        ReflectionTestUtils.setField(qrTokenService, "publicBaseUrl", "http://localhost:8080");

        QrTokenRequest request = buildRequest();

        when(qrTokenRepository.findByGarmentUnitId(1L)).thenReturn(Optional.empty());
        when(qrTokenRepository.existsByToken(anyString())).thenReturn(false);
        when(qrTokenRepository.save(any(QrToken.class))).thenAnswer(invocation -> {
            QrToken qrToken = invocation.getArgument(0);
            qrToken.setId(1L);
            return qrToken;
        });

        QrTokenResponse response = qrTokenService.generateQrToken(request);

        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo(1L);
        assertThat(response.getGarmentUnitId()).isEqualTo(1L);
        assertThat(response.getToken()).startsWith("OC-2026-0001-");
        assertThat(response.getUrlPublica()).startsWith("http://localhost:8080/api/public/qr/");
        assertThat(response.getEstado()).isEqualTo("ACTIVO");
        assertThat(response.getFechaCreacion()).isNotNull();
        assertThat(response.getFechaUltimoEscaneo()).isNull();
        assertThat(response.getCantidadEscaneos()).isEqualTo(0);

        verify(qrTokenRepository).findByGarmentUnitId(1L);
        verify(qrTokenRepository).existsByToken(anyString());
        verify(qrTokenRepository).save(any(QrToken.class));
    }

    @Test
    @DisplayName("Con la tienda React, el QR apunta a /verificar/{token}")
    void generateQrTokenShouldUseConfiguredVerifyPath() {
        ReflectionTestUtils.setField(qrTokenService, "publicBaseUrl", "https://origincrow.co");
        ReflectionTestUtils.setField(qrTokenService, "qrVerifyPath", "/verificar/{token}");

        when(qrTokenRepository.findByGarmentUnitId(1L)).thenReturn(Optional.empty());
        when(qrTokenRepository.existsByToken(anyString())).thenReturn(false);
        when(qrTokenRepository.save(any(QrToken.class))).thenAnswer(invocation -> invocation.getArgument(0));

        QrTokenResponse response = qrTokenService.generateQrToken(buildRequest());

        assertThat(response.getUrlPublica()).isEqualTo("https://origincrow.co/verificar/" + response.getToken());
    }

    @Test
    @DisplayName("Un QR creado antes sigue la URL pública actual (túnel nuevo o dominio definitivo)")
    void existingQrShouldFollowCurrentPublicUrl() {
        ReflectionTestUtils.setField(qrTokenService, "publicBaseUrl", "https://tienda.trycloudflare.com/");
        ReflectionTestUtils.setField(qrTokenService, "qrVerifyPath", "/verificar/{token}");
        when(qrTokenRepository.findByToken("OC-2026-0001-B04D")).thenReturn(Optional.of(buildQrToken()));

        QrTokenResponse response = qrTokenService.getQrTokenByToken("OC-2026-0001-B04D");

        assertThat(response.getUrlPublica()).isEqualTo("https://tienda.trycloudflare.com/verificar/OC-2026-0001-B04D");
    }

    @Test
    @DisplayName("Una ruta de QR vacía o sin {token} vuelve a la ficha del API")
    void generateQrTokenShouldFallBackWhenPathIsInvalid() {
        ReflectionTestUtils.setField(qrTokenService, "publicBaseUrl", "http://localhost:8080");
        ReflectionTestUtils.setField(qrTokenService, "qrVerifyPath", "/verificar");

        when(qrTokenRepository.findByGarmentUnitId(1L)).thenReturn(Optional.empty());
        when(qrTokenRepository.existsByToken(anyString())).thenReturn(false);
        when(qrTokenRepository.save(any(QrToken.class))).thenAnswer(invocation -> invocation.getArgument(0));

        QrTokenResponse response = qrTokenService.generateQrToken(buildRequest());

        assertThat(response.getUrlPublica())
                .isEqualTo("http://localhost:8080/api/public/qr/" + response.getToken() + "/authenticity");
    }

    @Test
    @DisplayName("Debe consultar autenticidad pública completa de una prenda por QR")
    void getPublicAuthenticityShouldReturnCompleteTraceability() {
        QrToken qrToken = buildQrToken();
        qrToken.setEstado("ACTIVO");
        qrToken.setCantidadEscaneos(0);
        qrToken.setFechaUltimoEscaneo(null);

        when(qrTokenRepository.findByToken("OC-2026-0001-B04D"))
                .thenReturn(Optional.of(qrToken));

        when(qrTokenRepository.save(any(QrToken.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        when(garmentClient.getGarmentUnitById(1L))
                .thenReturn(buildGarmentResponse());

        when(catalogClient.getProduct(1L))
                .thenReturn(buildProductResponse());

        when(catalogClient.getDesign(1L))
                .thenReturn(buildDesignResponse());

        QrAuthenticityResponse response =
                qrTokenService.getPublicAuthenticity("OC-2026-0001-B04D");

        assertThat(response).isNotNull();
        assertThat(response.autenticidad()).isEqualTo("AUTENTICA");
        assertThat(response.mensaje()).contains("Prenda auténtica");
        assertThat(response.token()).isEqualTo("OC-2026-0001-B04D");
        assertThat(response.estadoQr()).isEqualTo("ACTIVO");
        assertThat(response.cantidadEscaneos()).isEqualTo(1);
        assertThat(response.fechaUltimoEscaneo()).isNotNull();

        assertThat(response.garmentUnitId()).isEqualTo(1L);
        assertThat(response.productId()).isEqualTo(1L);
        assertThat(response.collectionId()).isEqualTo(1L);
        assertThat(response.designId()).isEqualTo(1L);
        assertThat(response.productionBatchId()).isEqualTo(1L);

        assertThat(response.numeroEdicion()).isEqualTo(1);
        assertThat(response.talla()).isEqualTo("M");
        assertThat(response.color()).isEqualTo("Negro");
        assertThat(response.estadoProduccion()).isEqualTo("CREADA");
        assertThat(response.estadoComercial()).isEqualTo("NO_DISPONIBLE");

        assertThat(response.productoNombre()).isEqualTo("Camiseta HU14");
        assertThat(response.productoCategoria()).isEqualTo("Camiseta");
        assertThat(response.productoPrecio()).isEqualByComparingTo(BigDecimal.valueOf(120000));
        assertThat(response.productoLimiteUnidades()).isEqualTo(5);

        assertThat(response.coleccionNombre()).isEqualTo("Colección HU14");
        assertThat(response.disenoNombre()).isEqualTo("Diseño HU14");
        assertThat(response.disenoImagenUrl()).isEqualTo("https://example.com/diseno-hu14.png");
        assertThat(response.disenoColorPrincipal()).isEqualTo("Negro");

        verify(qrTokenRepository).save(any(QrToken.class));
        verify(garmentClient).getGarmentUnitById(1L);
        verify(catalogClient).getProduct(1L);
        verify(catalogClient).getDesign(1L);
    }

    @Test
    @DisplayName("Debe lanzar excepción si el QR público no está activo")
    void getPublicAuthenticityShouldThrowWhenQrIsInactive() {
        QrToken qrToken = buildQrToken();
        qrToken.setEstado("INACTIVO");

        when(qrTokenRepository.findByToken("OC-2026-0001-B04D"))
                .thenReturn(Optional.of(qrToken));

        assertThatThrownBy(() -> qrTokenService.getPublicAuthenticity("OC-2026-0001-B04D"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("El QR no está activo");

        verify(qrTokenRepository, never()).save(any(QrToken.class));
        verifyNoInteractions(garmentClient);
        verifyNoInteractions(catalogClient);
    }

    @Test
    @DisplayName("Debe lanzar excepción si la prenda ya tiene QR generado")
    void generateQrTokenShouldThrowBusinessExceptionWhenGarmentAlreadyHasQr() {
        QrTokenRequest request = new QrTokenRequest();
        request.setGarmentUnitId(1L);

        when(garmentClient.getGarmentUnitById(1L)).thenReturn(buildGarmentResponse());
        when(qrTokenRepository.findByGarmentUnitId(1L))
                .thenReturn(Optional.of(buildQrToken()));

        assertThatThrownBy(() -> qrTokenService.generateQrToken(request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("La prenda ya tiene un código QR asignado");
    }

    @Test
    @DisplayName("Debe listar todos los QR")
    void getAllQrTokensShouldReturnQrTokens() {
        when(qrTokenRepository.findAll()).thenReturn(List.of(buildQrToken()));

        List<QrTokenResponse> response = qrTokenService.getAllQrTokens();

        assertThat(response).hasSize(1);
        assertThat(response.get(0).getId()).isEqualTo(1L);
        assertThat(response.get(0).getToken()).isEqualTo("OC-2026-0001-B04D");

        verify(qrTokenRepository).findAll();
    }

    @Test
    @DisplayName("Debe buscar QR por ID")
    void getQrTokenByIdShouldReturnQrToken() {
        when(qrTokenRepository.findById(1L)).thenReturn(Optional.of(buildQrToken()));

        QrTokenResponse response = qrTokenService.getQrTokenById(1L);

        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo(1L);
        assertThat(response.getEstado()).isEqualTo("ACTIVO");

        verify(qrTokenRepository).findById(1L);
    }

    @Test
    @DisplayName("Debe lanzar excepción cuando el QR no existe por ID")
    void getQrTokenByIdShouldThrowExceptionWhenQrDoesNotExist() {
        when(qrTokenRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> qrTokenService.getQrTokenById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("QR no encontrado");

        verify(qrTokenRepository).findById(99L);
    }

    @Test
    @DisplayName("Debe buscar QR por token")
    void getQrTokenByTokenShouldReturnQrToken() {
        when(qrTokenRepository.findByToken("OC-2026-0001-B04D"))
                .thenReturn(Optional.of(buildQrToken()));

        QrTokenResponse response = qrTokenService.getQrTokenByToken("OC-2026-0001-B04D");

        assertThat(response).isNotNull();
        assertThat(response.getToken()).isEqualTo("OC-2026-0001-B04D");

        verify(qrTokenRepository).findByToken("OC-2026-0001-B04D");
    }

    @Test
    @DisplayName("Debe buscar QR por garmentUnitId")
    void getQrTokenByGarmentUnitIdShouldReturnQrToken() {
        when(qrTokenRepository.findByGarmentUnitId(1L))
                .thenReturn(Optional.of(buildQrToken()));

        QrTokenResponse response = qrTokenService.getQrTokenByGarmentUnitId(1L);

        assertThat(response).isNotNull();
        assertThat(response.getGarmentUnitId()).isEqualTo(1L);

        verify(qrTokenRepository).findByGarmentUnitId(1L);
    }

    @Test
    @DisplayName("Debe lanzar excepción cuando la prenda no tiene QR")
    void getQrTokenByGarmentUnitIdShouldThrowExceptionWhenGarmentHasNoQr() {
        when(qrTokenRepository.findByGarmentUnitId(99L))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> qrTokenService.getQrTokenByGarmentUnitId(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("La prenda no tiene QR generado");

        verify(qrTokenRepository).findByGarmentUnitId(99L);
    }

    @Test
    @DisplayName("Debe escanear QR activo y aumentar cantidad de escaneos")
    void scanQrTokenShouldIncreaseScanCount() {
        QrToken qrToken = buildQrToken();

        when(qrTokenRepository.findByToken("OC-2026-0001-B04D"))
                .thenReturn(Optional.of(qrToken));

        when(qrTokenRepository.save(any(QrToken.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        QrTokenResponse response = qrTokenService.scanQrToken("OC-2026-0001-B04D");

        assertThat(response.getCantidadEscaneos()).isEqualTo(4);
        assertThat(response.getFechaUltimoEscaneo()).isNotNull();
        assertThat(response.getEstado()).isEqualTo("ACTIVO");

        verify(qrTokenRepository).findByToken("OC-2026-0001-B04D");
        verify(qrTokenRepository).save(any(QrToken.class));
    }

    @Test
    @DisplayName("No debe escanear un QR inactivo")
    void scanQrTokenShouldThrowBusinessExceptionWhenQrIsInactive() {
        QrToken qrToken = buildQrToken();
        qrToken.setEstado("INACTIVO");

        when(qrTokenRepository.findByToken("OC-2026-0001-B04D"))
                .thenReturn(Optional.of(qrToken));

        assertThatThrownBy(() -> qrTokenService.scanQrToken("OC-2026-0001-B04D"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("El QR no está activo");

        verify(qrTokenRepository).findByToken("OC-2026-0001-B04D");
    }

    @Test
    @DisplayName("Debe generar imagen PNG del QR")
    void generateQrImageShouldReturnPngBytes() {
        when(qrTokenRepository.findByToken("OC-2026-0001-B04D"))
                .thenReturn(Optional.of(buildQrToken()));

        byte[] image = qrTokenService.generateQrImage("OC-2026-0001-B04D");

        assertThat(image).isNotNull();
        assertThat(image.length).isGreaterThan(0);

        verify(qrTokenRepository).findByToken("OC-2026-0001-B04D");
    }

    @Test
    @DisplayName("Debe lanzar excepción al generar imagen si el QR no existe")
    void generateQrImageShouldThrowExceptionWhenQrDoesNotExist() {
        when(qrTokenRepository.findByToken("NO-EXISTE"))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> qrTokenService.generateQrImage("NO-EXISTE"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("QR no encontrado");

        verify(qrTokenRepository).findByToken("NO-EXISTE");
    }

    private QrTokenRequest buildRequest() {
        QrTokenRequest request = new QrTokenRequest();
        request.setGarmentUnitId(1L);
        return request;
    }

    private QrToken buildQrToken() {
        QrToken qrToken = new QrToken();
        qrToken.setId(1L);
        qrToken.setGarmentUnitId(1L);
        qrToken.setToken("OC-2026-0001-B04D");
        qrToken.setUrlPublica("http://localhost:8080/api/public/qr/OC-2026-0001-B04D");
        qrToken.setEstado("ACTIVO");
        qrToken.setFechaCreacion(LocalDateTime.now());
        qrToken.setFechaUltimoEscaneo(null);
        qrToken.setCantidadEscaneos(3);
        return qrToken;
    }

        private GarmentUnitClientResponse buildGarmentResponse() {
        return new GarmentUnitClientResponse(
                1L,
                1L,
                1L,
                1L,
                1L,
                1,
                "M",
                "Negro",
                "CREADA",
                "NO_DISPONIBLE",
                "PRODUCCION",
                LocalDateTime.now(),
                LocalDateTime.now()
        );
    }

    private ProductClientResponse buildProductResponse() {
    return new ProductClientResponse(
            1L,
            "Camiseta HU14",
            "Producto para prueba HU14",
            "Camiseta",
            BigDecimal.valueOf(120000),
            "ACTIVO",
            LocalDateTime.now(),
            1L,
            "Colección HU14",
            1L,
            "Diseño HU14",
            5,
            "camiseta-hu14",
            null
    );
    }

    private DesignClientResponse buildDesignResponse() {
        return new DesignClientResponse(
                1L,
                "Diseño HU14",
                "Diseño para prueba HU14",
                "https://example.com/diseno-hu14.png",
                "Negro",
                "ACTIVO",
                LocalDateTime.now(),
                1L,
                "Colección HU14"
        );
    }

    @Test
    @DisplayName("Cada escaneo público queda en el historial con su resultado")
    void publicScansAreRecorded() {
        QrToken active = new QrToken(1L, 5L, "OC-2026-0005-AAAA", "url", "ACTIVO", LocalDateTime.now(), null, 2);
        QrToken inactive = new QrToken(2L, 6L, "OC-2026-0006-BBBB", "url", "INACTIVO", LocalDateTime.now(), null, 0);

        when(qrTokenRepository.findByToken("OC-2026-0005-AAAA")).thenReturn(Optional.of(active));
        when(qrTokenRepository.findByToken("OC-2026-0006-BBBB")).thenReturn(Optional.of(inactive));
        when(qrTokenRepository.findByToken("FALSO-123")).thenReturn(Optional.empty());
        when(qrTokenRepository.save(any(QrToken.class))).thenAnswer(invocation -> invocation.getArgument(0));

        assertThat(qrTokenService.scanQrToken("OC-2026-0005-AAAA").getCantidadEscaneos()).isEqualTo(3);
        verify(scanRecorder).record("OC-2026-0005-AAAA", active, QrScanRecorder.AUTENTICA);

        assertThatThrownBy(() -> qrTokenService.scanQrToken("OC-2026-0006-BBBB"))
                .isInstanceOf(BusinessException.class);
        verify(scanRecorder).record("OC-2026-0006-BBBB", inactive, QrScanRecorder.INACTIVO);

        assertThatThrownBy(() -> qrTokenService.getPublicAuthenticity("FALSO-123"))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(scanRecorder).record("FALSO-123", null, QrScanRecorder.NO_ENCONTRADO);
    }

    @Test
    @DisplayName("Consulta el historial de escaneos con filtro por resultado o por QR")
    void readsScanHistory() {
        QrScanLog scan = new QrScanLog();
        scan.setId(9L);
        scan.setTokenConsultado("FALSO-123");
        scan.setResultado("NO_ENCONTRADO");
        scan.setFecha(LocalDateTime.now());

        when(scanLogRepository.findTop200ByResultadoOrderByFechaDescIdDesc("NO_ENCONTRADO")).thenReturn(List.of(scan));
        when(scanLogRepository.findTop200ByOrderByFechaDescIdDesc()).thenReturn(List.of(scan));
        when(qrTokenRepository.existsById(1L)).thenReturn(true);
        when(qrTokenRepository.existsById(99L)).thenReturn(false);
        when(scanLogRepository.findByQrTokenIdOrderByFechaDescIdDesc(1L)).thenReturn(List.of());

        assertThat(qrTokenService.getScanLogs("no_encontrado")).extracting("tokenConsultado").containsExactly("FALSO-123");
        assertThat(qrTokenService.getScanLogs(null)).hasSize(1);
        assertThat(qrTokenService.getScanLogsByQrToken(1L)).isEmpty();

        assertThatThrownBy(() -> qrTokenService.getScanLogs("RARO"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Resultado no válido");
        assertThatThrownBy(() -> qrTokenService.getScanLogsByQrToken(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
