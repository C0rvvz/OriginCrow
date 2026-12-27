package com.origincrow.productionservice.controller;

import com.origincrow.productionservice.dto.FinishProductionResponse;
import com.origincrow.productionservice.exception.BusinessException;
import com.origincrow.productionservice.service.interfaces.ProductionFlowService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProductionFlowController.class)
class ProductionFlowControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProductionFlowService productionFlowService;

    @Test
    @DisplayName("POST finish devuelve la prenda en calidad")
    void finishesProduction() throws Exception {
        when(productionFlowService.finishProduction(7L))
                .thenReturn(new FinishProductionResponse(7L, "EN_CALIDAD", 3, 3, "ok"));

        mockMvc.perform(post("/api/production-steps/garment-unit/7/finish"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estadoProduccion").value("EN_CALIDAD"));
    }

    @Test
    @DisplayName("POST finish responde 400 si faltan pasos")
    void returnsBadRequestWhenStepsMissing() throws Exception {
        when(productionFlowService.finishProduction(7L))
                .thenThrow(new BusinessException("Faltan pasos obligatorios por completar: ESTAMPADO"));

        mockMvc.perform(post("/api/production-steps/garment-unit/7/finish"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("Faltan pasos obligatorios por completar: ESTAMPADO"));
    }
}
