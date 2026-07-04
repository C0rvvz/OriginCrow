package com.origincrow.qrservice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.origincrow.qrservice.dto.QrTokenRequest;
import com.origincrow.qrservice.dto.QrTokenResponse;
import com.origincrow.qrservice.dto.QrAuthenticityResponse;
import com.origincrow.qrservice.service.interfaces.QrTokenService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;


import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.http.MediaType.IMAGE_PNG;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(QrTokenController.class)
class QrTokenControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private QrTokenService qrTokenService;

    @Test
    @DisplayName("POST /api/qr-tokens debe generar un QR")
    void generateQrTokenShouldReturnQrToken() throws Exception {
        QrTokenRequest request = buildRequest();

        when(qrTokenService.generateQrToken(any(QrTokenRequest.class)))
                .thenReturn(buildResponse());

        mockMvc.perform(post("/api/qr-tokens")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.garmentUnitId").value(1))
                .andExpect(jsonPath("$.token").value("OC-2026-0001-B04D"))
                .andExpect(jsonPath("$.estado").value("ACTIVO"))
                .andExpect(jsonPath("$.cantidadEscaneos").value(3));

        Mockito.verify(qrTokenService).generateQrToken(any(QrTokenRequest.class));
    }

    @Test
    @DisplayName("GET /api/qr-tokens debe listar QR")
    void getAllQrTokensShouldReturnQrTokens() throws Exception {
        when(qrTokenService.getAllQrTokens())
                .thenReturn(List.of(buildResponse()));

        mockMvc.perform(get("/api/qr-tokens"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].token").value("OC-2026-0001-B04D"));

        Mockito.verify(qrTokenService).getAllQrTokens();
    }

    @Test
    @DisplayName("GET /api/qr-tokens/{id} debe retornar QR por ID")
    void getQrTokenByIdShouldReturnQrToken() throws Exception {
        when(qrTokenService.getQrTokenById(1L))
                .thenReturn(buildResponse());

        mockMvc.perform(get("/api/qr-tokens/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.estado").value("ACTIVO"));

        Mockito.verify(qrTokenService).getQrTokenById(1L);
    }

    @Test
    @DisplayName("GET /api/qr-tokens/garment-unit/{garmentUnitId} debe retornar QR por prenda")
    void getQrTokenByGarmentUnitIdShouldReturnQrToken() throws Exception {
        when(qrTokenService.getQrTokenByGarmentUnitId(1L))
                .thenReturn(buildResponse());

        mockMvc.perform(get("/api/qr-tokens/garment-unit/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.garmentUnitId").value(1));

        Mockito.verify(qrTokenService).getQrTokenByGarmentUnitId(1L);
    }

    @Test
    @DisplayName("GET /api/public/qr/{token} debe escanear QR público")
    void scanQrTokenShouldReturnQrToken() throws Exception {
        QrTokenResponse scannedResponse = new QrTokenResponse(
                1L,
                1L,
                "OC-2026-0001-B04D",
                "http://localhost:8080/api/public/qr/OC-2026-0001-B04D",
                "ACTIVO",
                LocalDateTime.now(),
                LocalDateTime.now(),
                4
        );

        when(qrTokenService.scanQrToken("OC-2026-0001-B04D"))
                .thenReturn(scannedResponse);

        mockMvc.perform(get("/api/public/qr/OC-2026-0001-B04D"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("OC-2026-0001-B04D"))
                .andExpect(jsonPath("$.cantidadEscaneos").value(4));

        Mockito.verify(qrTokenService).scanQrToken("OC-2026-0001-B04D");
    }

    @Test
    @DisplayName("GET /api/qr-tokens/{token}/image debe retornar imagen PNG")
    void generateQrImageShouldReturnPngImage() throws Exception {
        byte[] pngBytes = new byte[]{(byte) 137, 80, 78, 71};

        when(qrTokenService.generateQrImage(anyString()))
                .thenReturn(pngBytes);

        mockMvc.perform(get("/api/qr-tokens/OC-2026-0001-B04D/image"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(IMAGE_PNG))
                .andExpect(content().bytes(pngBytes));

        Mockito.verify(qrTokenService).generateQrImage("OC-2026-0001-B04D");
    }

    @Test
    @DisplayName("GET /api/public/qr/{token}/authenticity debe retornar autenticidad pública")
    void getPublicAuthenticityShouldReturnTraceability() throws Exception {
        when(qrTokenService.getPublicAuthenticity("OC-2026-0001-B04D"))
                .thenReturn(buildAuthenticityResponse());

        mockMvc.perform(get("/api/public/qr/OC-2026-0001-B04D/authenticity"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.autenticidad").value("AUTENTICA"))
                .andExpect(jsonPath("$.mensaje").value("Prenda auténtica verificada por Origin Crow"))
                .andExpect(jsonPath("$.token").value("OC-2026-0001-B04D"))
                .andExpect(jsonPath("$.estadoQr").value("ACTIVO"))
                .andExpect(jsonPath("$.garmentUnitId").value(1))
                .andExpect(jsonPath("$.productId").value(1))
                .andExpect(jsonPath("$.collectionId").value(1))
                .andExpect(jsonPath("$.designId").value(1))
                .andExpect(jsonPath("$.productionBatchId").value(1))
                .andExpect(jsonPath("$.productoNombre").value("Camiseta HU14"))
                .andExpect(jsonPath("$.coleccionNombre").value("Colección HU14"))
                .andExpect(jsonPath("$.disenoNombre").value("Diseño HU14"));

        Mockito.verify(qrTokenService).getPublicAuthenticity("OC-2026-0001-B04D");
    }

    private QrTokenRequest buildRequest() {
        QrTokenRequest request = new QrTokenRequest();
        request.setGarmentUnitId(1L);
        return request;
    }

    private QrTokenResponse buildResponse() {
        return new QrTokenResponse(
                1L,
                1L,
                "OC-2026-0001-B04D",
                "http://localhost:8080/api/public/qr/OC-2026-0001-B04D",
                "ACTIVO",
                LocalDateTime.now(),
                null,
                3
        );
    }

    private QrAuthenticityResponse buildAuthenticityResponse() {
        return new QrAuthenticityResponse(
                "AUTENTICA",
                "Prenda auténtica verificada por Origin Crow",

                1L,
                "OC-2026-0001-B04D",
                "http://localhost:8080/api/public/qr/OC-2026-0001-B04D/authenticity",
                "ACTIVO",
                1,
                LocalDateTime.now(),
                LocalDateTime.now(),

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

                "Camiseta HU14",
                "Camiseta",
                BigDecimal.valueOf(120000),
                5,

                "Colección HU14",

                "Diseño HU14",
                "https://example.com/diseno-hu14.png",
                "Negro"
        );
    }
}