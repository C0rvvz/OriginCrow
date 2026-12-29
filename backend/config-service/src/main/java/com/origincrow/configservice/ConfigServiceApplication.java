package com.origincrow.configservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.config.server.EnableConfigServer;

/**
 * Configuración centralizada (Spring Cloud Config, sección 21.5 de la documentación).
 * Sirve la configuración común y la de cada microservicio desde src/main/resources/configuracion
 * (perfil "native"); se puede apuntar a otra carpeta o a un repositorio Git con CONFIG_UBICACION.
 * Los secretos (claves de BD, JWT, Brevo, Turnstile) NO van aquí: siguen en el .env o en los Secret de Kubernetes.
 */
@SpringBootApplication
@EnableConfigServer
public class ConfigServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(ConfigServiceApplication.class, args);
    }
}
