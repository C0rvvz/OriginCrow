package com.origincrow.salesservice.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.time.Clock;

@Configuration
@EnableConfigurationProperties(OrderProperties.class)
public class OrderConfig {

    /** Reloj inyectable: en las pruebas se reemplaza por uno fijo para simular el paso del tiempo. */
    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }

    /** Activa la tarea que vence reservas. Se puede apagar con origin.orders.scheduler-enabled=false. */
    @Configuration
    @EnableScheduling
    @ConditionalOnProperty(prefix = "origin.orders", name = "scheduler-enabled", havingValue = "true", matchIfMissing = true)
    static class SchedulingConfig {
    }
}
