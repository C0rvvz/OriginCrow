package com.origincrow.authservice.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.Map;

/**
 * Envía correos por la API de Brevo (plan gratis de 300 correos al día), sin servidor SMTP propio.
 * Sin BREVO_API_KEY no envía nada: deja el contenido en el registro de auth-service para probar en local.
 */
@Service
public class CorreoService {

    private static final Logger log = LoggerFactory.getLogger(CorreoService.class);

    private final RestClient http = RestClient.create();
    private final String apiKey;
    private final String remitente;
    private final String nombreRemitente;

    public CorreoService(@Value("${app.mail.brevo-api-key:}") String apiKey,
                         @Value("${app.mail.from:}") String remitente,
                         @Value("${app.mail.from-name:Origin Crow}") String nombreRemitente) {
        this.apiKey = apiKey.trim();
        this.remitente = remitente.trim();
        this.nombreRemitente = nombreRemitente.trim();
    }

    public boolean configurado() {
        return !apiKey.isEmpty() && !remitente.isEmpty();
    }

    /** Devuelve true si el proveedor aceptó el correo. Nunca lanza: un fallo de correo no debe romper la petición. */
    public boolean enviar(String para, String nombre, String asunto, String html, String textoPlano) {
        if (!configurado()) {
            log.warn("Correo sin configurar (BREVO_API_KEY / MAIL_FROM). Para {} · {}\n{}", para, asunto, textoPlano);
            return false;
        }
        try {
            http.post().uri("https://api.brevo.com/v3/smtp/email")
                    .header("api-key", apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.APPLICATION_JSON)
                    .body(Map.of(
                            "sender", Map.of("name", nombreRemitente, "email", remitente),
                            "to", List.of(Map.of("email", para, "name", nombre == null || nombre.isBlank() ? para : nombre)),
                            "subject", asunto,
                            "htmlContent", html,
                            "textContent", textoPlano))
                    .retrieve().toBodilessEntity();
            return true;
        } catch (RestClientException e) {
            log.error("No se pudo enviar el correo a {}: {}", para, e.getMessage());
            return false;
        }
    }
}
