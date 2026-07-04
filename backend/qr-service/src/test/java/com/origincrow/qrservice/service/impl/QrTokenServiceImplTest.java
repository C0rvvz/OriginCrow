package com.origincrow.qrservice.service.impl;

import com.origincrow.qrservice.client.GarmentClient;
import com.origincrow.qrservice.client.GarmentUnitClientResponse;
import com.origincrow.qrservice.dto.QrTokenRequest;
import com.origincrow.qrservice.dto.QrTokenResponse;
import com.origincrow.qrservice.entity.QrToken;
import com.origincrow.qrservice.exception.BusinessException;
import com.origincrow.qrservice.exception.ResourceNotFoundException;
import com.origincrow.qrservice.repository.QrTokenRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class QrTokenServiceImplTest {

    @Mock
    private QrTokenRepository qrTokenRepository;

    @Mock
    private GarmentClient garmentClient;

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
                null,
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
}