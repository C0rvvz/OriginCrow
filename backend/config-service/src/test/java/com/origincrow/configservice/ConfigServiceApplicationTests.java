package com.origincrow.configservice;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = "spring.security.user.password=clave-de-prueba")
class ConfigServiceApplicationTests {

    @Autowired
    private TestRestTemplate http;

    @Test
    @DisplayName("Sin usuario no entrega la configuración; con usuario entrega la común y la del servicio")
    void protegeYSirve() {
        assertThat(http.getForEntity("/sales-service/default", String.class).getStatusCode().value()).isEqualTo(401);
        ResponseEntity<String> r = http.withBasicAuth("origin", "clave-de-prueba").getForEntity("/sales-service/default", String.class);
        assertThat(r.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(r.getBody()).contains("sales-service.yml").contains("application.yml");
        assertThat(http.getForEntity("/actuator/health", String.class).getStatusCode().is2xxSuccessful()).isTrue();
    }
}
