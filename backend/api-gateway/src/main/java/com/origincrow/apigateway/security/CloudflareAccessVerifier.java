package com.origincrow.apigateway.security;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.math.BigInteger;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.RSAPublicKeySpec;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * Zero Trust en el origen: verifica la cabecera Cf-Access-Jwt-Assertion que agrega Cloudflare Access
 * cuando alguien del equipo entra por el sitio del administrador.
 *
 * Así, aunque alguien robe el token de un empleado o llegue al servidor sin pasar por Cloudflare,
 * no puede usar las rutas del equipo: Cloudflare firma ese token (RS256) y aquí se comprueba la firma
 * con las llaves públicas del equipo, la audiencia (AUD de la aplicación), el emisor y la vigencia.
 *
 * Se activa con CF_ACCESS_TEAM_DOMAIN (p. ej. origincrow.cloudflareaccess.com) y CF_ACCESS_AUD.
 * Sin esas variables queda apagado (trabajo en local o túnel rápido sin dominio).
 */
public class CloudflareAccessVerifier {

    public static final String HEADER = "Cf-Access-Jwt-Assertion";
    private static final Logger log = LoggerFactory.getLogger(CloudflareAccessVerifier.class);
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final Duration REFRESCO_LLAVES = Duration.ofHours(1);
    private static final long TOLERANCIA_SEGUNDOS = 30;

    /** Resultado: identidad que Cloudflare confirmó. */
    public record Identidad(String correo, String sub) {
    }

    private final String emisor;
    private final String audiencia;
    private final Supplier<String> llavesJson;
    private final Clock reloj;
    private final Map<String, PublicKey> llaves = new ConcurrentHashMap<>();
    private volatile Instant llavesCargadas = Instant.EPOCH;

    public CloudflareAccessVerifier(String dominioEquipo, String audiencia) {
        this(dominioEquipo, audiencia, descargador(dominioEquipo), Clock.systemUTC());
    }

    CloudflareAccessVerifier(String dominioEquipo, String audiencia, Supplier<String> llavesJson, Clock reloj) {
        String d = dominioEquipo == null ? "" : dominioEquipo.trim().replaceFirst("^https?://", "").replaceAll("/+$", "");
        this.emisor = d.isEmpty() ? "" : "https://" + d;
        this.audiencia = audiencia == null ? "" : audiencia.trim();
        this.llavesJson = llavesJson;
        this.reloj = reloj;
    }

    public boolean activo() {
        return !emisor.isEmpty() && !audiencia.isEmpty();
    }

    /** Devuelve la identidad si el token es válido; vacío si falta, está vencido, mal firmado o es de otra aplicación. */
    public Optional<Identidad> verificar(String jwt) {
        if (!activo() || jwt == null || jwt.isBlank() || jwt.length() > 8192) return Optional.empty();
        String[] partes = jwt.trim().split("\\.");
        if (partes.length != 3) return Optional.empty();
        try {
            JsonNode cabecera = JSON.readTree(b64(partes[0]));
            JsonNode datos = JSON.readTree(b64(partes[1]));
            if (!"RS256".equals(cabecera.path("alg").asText())) return Optional.empty();
            PublicKey llave = llave(cabecera.path("kid").asText(""));
            if (llave == null) return Optional.empty();
            Signature firma = Signature.getInstance("SHA256withRSA");
            firma.initVerify(llave);
            firma.update((partes[0] + "." + partes[1]).getBytes(StandardCharsets.US_ASCII));
            if (!firma.verify(Base64.getUrlDecoder().decode(partes[2]))) return Optional.empty();

            long ahora = reloj.instant().getEpochSecond();
            if (datos.path("exp").asLong(0) + TOLERANCIA_SEGUNDOS < ahora) return Optional.empty();
            if (datos.has("nbf") && datos.path("nbf").asLong(0) - TOLERANCIA_SEGUNDOS > ahora) return Optional.empty();
            if (!emisor.equals(datos.path("iss").asText())) return Optional.empty();
            if (!contieneAudiencia(datos.path("aud"))) return Optional.empty();
            return Optional.of(new Identidad(datos.path("email").asText("").toLowerCase(Locale.ROOT), datos.path("sub").asText("")));
        } catch (IOException | GeneralSecurityException | IllegalArgumentException e) {
            log.debug("Token de Cloudflare Access rechazado: {}", e.getMessage());
            return Optional.empty();
        }
    }

    private boolean contieneAudiencia(JsonNode aud) {
        if (aud.isArray()) {
            for (JsonNode a : aud) if (audiencia.equals(a.asText())) return true;
            return false;
        }
        return audiencia.equals(aud.asText());
    }

    private PublicKey llave(String kid) throws IOException, GeneralSecurityException {
        boolean viejas = llavesCargadas.plus(REFRESCO_LLAVES).isBefore(reloj.instant());
        if (viejas || !llaves.containsKey(kid)) cargarLlaves();
        return llaves.get(kid);
    }

    private synchronized void cargarLlaves() throws IOException, GeneralSecurityException {
        // no pedir las llaves más de una vez cada 30 s aunque lleguen tokens con kid desconocido
        if (llavesCargadas.plusSeconds(30).isAfter(reloj.instant()) && !llaves.isEmpty()) return;
        String json = llavesJson.get();
        if (json == null) return;
        JsonNode keys = JSON.readTree(json).path("keys");
        KeyFactory kf = KeyFactory.getInstance("RSA");
        Map<String, PublicKey> nuevas = new ConcurrentHashMap<>();
        for (JsonNode k : keys) {
            if (!"RSA".equals(k.path("kty").asText())) continue;
            BigInteger n = new BigInteger(1, Base64.getUrlDecoder().decode(k.path("n").asText()));
            BigInteger e = new BigInteger(1, Base64.getUrlDecoder().decode(k.path("e").asText()));
            nuevas.put(k.path("kid").asText(), kf.generatePublic(new RSAPublicKeySpec(n, e)));
        }
        if (!nuevas.isEmpty()) {
            llaves.clear();
            llaves.putAll(nuevas);
        }
        llavesCargadas = reloj.instant();
    }

    private static byte[] b64(String s) {
        return Base64.getUrlDecoder().decode(s);
    }

    private static Supplier<String> descargador(String dominioEquipo) {
        HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
        return () -> {
            try {
                String d = dominioEquipo.trim().replaceFirst("^https?://", "").replaceAll("/+$", "");
                HttpRequest r = HttpRequest.newBuilder(URI.create("https://" + d + "/cdn-cgi/access/certs"))
                        .timeout(Duration.ofSeconds(5)).GET().build();
                HttpResponse<String> res = http.send(r, HttpResponse.BodyHandlers.ofString());
                return res.statusCode() == 200 ? res.body() : null;
            } catch (IOException e) {
                log.error("No se pudieron descargar las llaves de Cloudflare Access: {}", e.getMessage());
                return null;
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return null;
            }
        };
    }
}
