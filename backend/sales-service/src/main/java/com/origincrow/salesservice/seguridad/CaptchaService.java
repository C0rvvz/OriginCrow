package com.origincrow.salesservice.seguridad;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.Map;

/**
 * Verificación "no soy un robot" con Cloudflare Turnstile (gratis, sin rompecabezas de imágenes).
 * El navegador recibe un token del widget y aquí se confirma con Cloudflare. Un token sirve una sola vez.
 * Sin TURNSTILE_SITE_KEY y TURNSTILE_SECRET_KEY queda apagada (para trabajar en local).
 * En la tienda se pide al hacer el pedido y al pagar (encabezado X-Captcha).
 */
@Service
public class CaptchaService {

    private static final Logger log = LoggerFactory.getLogger(CaptchaService.class);
    static final String MENSAJE = "Confirma que no eres un robot y vuelve a intentarlo.";

    private final String siteKey;
    private final String secret;
    private final String urlVerificar;
    private final RestClient http;

    public CaptchaService(@Value("${app.captcha.site-key:}") String siteKey,
                          @Value("${app.captcha.secret-key:}") String secret,
                          @Value("${app.captcha.verify-url:https://challenges.cloudflare.com/turnstile/v0/siteverify}") String urlVerificar) {
        this.siteKey = siteKey.trim();
        this.secret = secret.trim();
        this.urlVerificar = urlVerificar;
        SimpleClientHttpRequestFactory f = new SimpleClientHttpRequestFactory();
        f.setConnectTimeout(5000);
        f.setReadTimeout(5000);
        this.http = RestClient.builder().requestFactory(f).build();
        if (!activo()) log.warn("Verificación anti-robots apagada: faltan TURNSTILE_SITE_KEY / TURNSTILE_SECRET_KEY");
    }

    public boolean activo() {
        return !siteKey.isEmpty() && !secret.isEmpty();
    }

    /** Clave pública para pintar el widget (null si está apagada). */
    public String siteKeyPublica() {
        return activo() ? siteKey : null;
    }

    /** Lanza CaptchaException si el token falta, ya se usó, venció o Cloudflare no lo aprueba. */
    public void validar(String token, String ip) {
        if (!activo()) return;
        if (token == null || token.isBlank() || token.length() > 2048) throw new CaptchaException(MENSAJE);
        Map<?, ?> r;
        try {
            r = consultar(token, ip);
        } catch (RestClientException e) {
            // si no se puede comprobar, no se deja pasar
            log.error("No se pudo consultar Turnstile: {}", e.getMessage());
            throw new CaptchaException("No pudimos comprobar que no eres un robot. Intenta de nuevo en un momento.", e);
        }
        if (r == null || !Boolean.TRUE.equals(r.get("success"))) {
            log.info("Turnstile rechazó un intento: {}", r == null ? "sin respuesta" : r.get("error-codes"));
            throw new CaptchaException(MENSAJE);
        }
    }

    /** Consulta a Cloudflare; separado para poder probarlo sin red. */
    protected Map<?, ?> consultar(String token, String ip) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("secret", secret);
        form.add("response", token);
        if (ip != null && !ip.isBlank()) form.add("remoteip", ip);
        return http.post().uri(urlVerificar).contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(form).retrieve().body(Map.class);
    }
}
