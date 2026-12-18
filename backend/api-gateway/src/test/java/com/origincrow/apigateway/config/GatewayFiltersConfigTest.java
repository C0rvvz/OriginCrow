package com.origincrow.apigateway.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.web.cors.CorsConfiguration;

import static org.assertj.core.api.Assertions.assertThat;

class GatewayFiltersConfigTest {

    private final GatewayFiltersConfig config = new GatewayFiltersConfig();

    @Test
    @DisplayName("Lee varios orígenes CORS separados por coma")
    void parsesMultipleOrigins() {
        assertThat(GatewayFiltersConfig.parseOrigins("http://localhost:5173, https://origincrow.co ,"))
                .containsExactly("http://localhost:5173", "https://origincrow.co");
    }

    @Test
    @DisplayName("La configuración CORS solo permite los orígenes y cabeceras definidos")
    void corsConfigurationIsRestrictive() {
        CorsConfiguration cors = config.corsConfiguration("http://localhost:5173");

        assertThat(cors.getAllowedOrigins()).containsExactly("http://localhost:5173");
        assertThat(cors.getAllowedHeaders()).containsExactly("Authorization", "Content-Type");
        assertThat(cors.getAllowCredentials()).isFalse();
        assertThat(cors.checkOrigin("https://sitio-malicioso.com")).isNull();
    }
}
