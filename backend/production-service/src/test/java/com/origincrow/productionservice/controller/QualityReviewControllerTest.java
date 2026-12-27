package com.origincrow.productionservice.controller;

import com.origincrow.productionservice.dto.QualityReviewRequest;
import com.origincrow.productionservice.dto.QualityReviewResponse;
import com.origincrow.productionservice.exception.BusinessException;
import com.origincrow.productionservice.service.interfaces.QualityReviewService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(QualityReviewController.class)
class QualityReviewControllerTest {

    private static final String BODY = """
            {"garmentUnitId":3,"tallaCorrecta":true,"colorCorrecto":true,"disenoCorrecto":true,
             "estampadoCorrecto":true,"acabadoCorrecto":true,"qrFunciona":true}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private QualityReviewService qualityReviewService;

    private QualityReviewResponse response() {
        return new QualityReviewResponse(1L, 3L, "APROBADA", true, true, true, true, true, true,
                null, 4L, LocalDateTime.now());
    }

    @Test
    @DisplayName("POST crea la revisión usando el usuario que envía el gateway")
    void createsReview() throws Exception {
        when(qualityReviewService.createReview(any(QualityReviewRequest.class), eq(4L))).thenReturn(response());

        mockMvc.perform(post("/api/quality-reviews")
                        .header("X-User-Id", "4")
                        .contentType(APPLICATION_JSON)
                        .content(BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.resultado").value("APROBADA"));
    }

    @Test
    @DisplayName("POST valida que vengan todos los puntos del checklist")
    void validatesChecklist() throws Exception {
        mockMvc.perform(post("/api/quality-reviews")
                        .contentType(APPLICATION_JSON)
                        .content("{\"garmentUnitId\":3}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Errores de negocio responden 400 y JSON mal formado también")
    void businessAndMalformedErrors() throws Exception {
        when(qualityReviewService.createReview(any(QualityReviewRequest.class), any()))
                .thenThrow(new BusinessException("Debe registrar una observación al rechazar la prenda"));

        mockMvc.perform(post("/api/quality-reviews").contentType(APPLICATION_JSON).content(BODY))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("Debe registrar una observación al rechazar la prenda"));

        mockMvc.perform(post("/api/quality-reviews").contentType(APPLICATION_JSON).content("{malo"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("GET lista revisiones")
    void listsReviews() throws Exception {
        when(qualityReviewService.getAllReviews()).thenReturn(List.of(response()));
        when(qualityReviewService.getReviewsByGarmentUnit(3L)).thenReturn(List.of(response()));

        mockMvc.perform(get("/api/quality-reviews")).andExpect(status().isOk());
        mockMvc.perform(get("/api/quality-reviews/garment-unit/3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].garmentUnitId").value(3));
    }
}
