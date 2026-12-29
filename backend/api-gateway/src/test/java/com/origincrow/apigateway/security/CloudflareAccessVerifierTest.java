package com.origincrow.apigateway.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.Signature;
import java.security.interfaces.RSAPublicKey;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CloudflareAccessVerifierTest {

    private static final String EQUIPO = "origincrow.cloudflareaccess.com";
    private static final String AUD = "aud-de-la-aplicacion-admin";
    private static final Instant AHORA = Instant.parse("2026-12-29T12:00:00Z");
    private KeyPair llaves;
    private KeyPair otras;
    private String jwks;
    private final AtomicInteger descargas = new AtomicInteger();

    @BeforeEach
    void preparar() throws Exception {
        KeyPairGenerator g = KeyPairGenerator.getInstance("RSA");
        g.initialize(2048);
        llaves = g.generateKeyPair();
        otras = g.generateKeyPair();
        RSAPublicKey pub = (RSAPublicKey) llaves.getPublic();
        jwks = "{\"keys\":[{\"kty\":\"RSA\",\"kid\":\"k1\",\"alg\":\"RS256\",\"n\":\"" + b64(sinCero(pub.getModulus().toByteArray()))
                + "\",\"e\":\"" + b64(sinCero(pub.getPublicExponent().toByteArray())) + "\"}]}";
    }

    private CloudflareAccessVerifier verificador() {
        return new CloudflareAccessVerifier(EQUIPO, AUD, () -> { descargas.incrementAndGet(); return jwks; }, Clock.fixed(AHORA, ZoneOffset.UTC));
    }

    private static byte[] sinCero(byte[] b) {
        return b.length > 1 && b[0] == 0 ? java.util.Arrays.copyOfRange(b, 1, b.length) : b;
    }

    private static String b64(byte[] b) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(b);
    }

    private String token(String alg, String kid, String datos, KeyPair firmaCon) throws Exception {
        String cab = b64(("{\"alg\":\"" + alg + "\",\"kid\":\"" + kid + "\",\"typ\":\"JWT\"}").getBytes(StandardCharsets.UTF_8));
        String cuerpo = b64(datos.getBytes(StandardCharsets.UTF_8));
        Signature s = Signature.getInstance("SHA256withRSA");
        s.initSign(firmaCon.getPrivate());
        s.update((cab + "." + cuerpo).getBytes(StandardCharsets.US_ASCII));
        return cab + "." + cuerpo + "." + b64(s.sign());
    }

    private String datos(String aud, long exp, String iss, String correo) {
        return "{\"aud\":[\"" + aud + "\"],\"email\":\"" + correo + "\",\"exp\":" + exp + ",\"iat\":" + (AHORA.getEpochSecond() - 60)
                + ",\"iss\":\"" + iss + "\",\"sub\":\"usuario-1\",\"type\":\"app\"}";
    }

    private String valido(String correo) throws Exception {
        return token("RS256", "k1", datos(AUD, AHORA.getEpochSecond() + 3600, "https://" + EQUIPO, correo), llaves);
    }

    @Test
    @DisplayName("Sin dominio del equipo ni AUD queda apagado y no exige nada")
    void apagado() {
        CloudflareAccessVerifier v = new CloudflareAccessVerifier("", "", () -> jwks, Clock.systemUTC());
        assertFalse(v.activo());
        assertTrue(v.verificar("lo-que-sea").isEmpty());
    }

    @Test
    @DisplayName("Acepta el token firmado por Cloudflare para esta aplicación y devuelve el correo")
    void aceptaValido() throws Exception {
        var id = verificador().verificar(valido("Admin@OriginCrow.com"));
        assertTrue(id.isPresent());
        assertEquals("admin@origincrow.com", id.get().correo());
    }

    @Test
    @DisplayName("Rechaza firma falsa, otra aplicación, otro emisor, vencido, alg none y basura")
    void rechazaManipulados() throws Exception {
        CloudflareAccessVerifier v = verificador();
        long exp = AHORA.getEpochSecond() + 3600;
        assertTrue(v.verificar(token("RS256", "k1", datos(AUD, exp, "https://" + EQUIPO, "a@b.co"), otras)).isEmpty(), "firmado con otra llave");
        assertTrue(v.verificar(token("RS256", "k1", datos("otra-app", exp, "https://" + EQUIPO, "a@b.co"), llaves)).isEmpty(), "otra audiencia");
        assertTrue(v.verificar(token("RS256", "k1", datos(AUD, exp, "https://atacante.cloudflareaccess.com", "a@b.co"), llaves)).isEmpty(), "otro equipo");
        assertTrue(v.verificar(token("RS256", "k1", datos(AUD, AHORA.getEpochSecond() - 120, "https://" + EQUIPO, "a@b.co"), llaves)).isEmpty(), "vencido");
        String sinFirma = b64("{\"alg\":\"none\",\"kid\":\"k1\"}".getBytes(StandardCharsets.UTF_8)) + "." + b64(datos(AUD, exp, "https://" + EQUIPO, "a@b.co").getBytes(StandardCharsets.UTF_8)) + ".";
        assertTrue(v.verificar(sinFirma).isEmpty(), "alg none");
        String bueno = valido("a@b.co");
        String cambiado = bueno.substring(0, bueno.indexOf('.') + 1) + b64(datos(AUD, exp, "https://" + EQUIPO, "otro@b.co").getBytes(StandardCharsets.UTF_8)) + bueno.substring(bueno.lastIndexOf('.'));
        assertTrue(v.verificar(cambiado).isEmpty(), "correo cambiado sin volver a firmar");
        assertTrue(v.verificar("basura").isEmpty());
        assertTrue(v.verificar(null).isEmpty());
    }

    @Test
    @DisplayName("Un kid desconocido no hace descargar las llaves en cada petición")
    void noAbusaDeLaDescarga() throws Exception {
        CloudflareAccessVerifier v = verificador();
        v.verificar(valido("a@b.co"));
        for (int i = 0; i < 20; i++) v.verificar(token("RS256", "kid-raro-" + i, datos(AUD, AHORA.getEpochSecond() + 60, "https://" + EQUIPO, "a@b.co"), llaves));
        assertTrue(descargas.get() <= 2, "descargas: " + descargas.get());
    }

    @Test
    @DisplayName("En el gateway: el equipo necesita Access del mismo correo; los clientes no")
    void filtroZeroTrust() throws Exception {
        AuthValidationClient auth = mock(AuthValidationClient.class);
        when(auth.validate("t-admin")).thenReturn(new AuthenticatedUser(1L, "admin@origincrow.com", Roles.ADMINISTRADOR));
        when(auth.validate("t-cliente")).thenReturn(new AuthenticatedUser(2L, "cliente@correo.com", Roles.CLIENTE));
        GatewayAuthFilter f = new GatewayAuthFilter(new AccessPolicy(), auth, verificador(), true);

        assertEquals(403, correr(f, "GET", "/api/auth/users", "t-admin", null), "admin sin pasar por Access");
        assertEquals(403, correr(f, "GET", "/api/auth/users", "t-admin", valido("intruso@gmail.com")), "Access de otra persona");
        assertEquals(200, correr(f, "GET", "/api/auth/users", "t-admin", valido("admin@origincrow.com")), "admin por el panel protegido");
        assertEquals(200, correr(f, "GET", "/api/orders/my", "t-cliente", null), "cliente en la tienda");
        assertEquals(200, correr(f, "GET", "/api/products", null, null), "ruta pública");
    }

    private int correr(GatewayAuthFilter f, String metodo, String ruta, String token, String access) throws Exception {
        MockHttpServletRequest r = new MockHttpServletRequest(metodo, ruta);
        r.setServletPath(ruta);
        if (token != null) r.addHeader("Authorization", "Bearer " + token);
        if (access != null) r.addHeader(CloudflareAccessVerifier.HEADER, access);
        MockHttpServletResponse res = new MockHttpServletResponse();
        f.doFilter(r, res, new MockFilterChain());
        return res.getStatus();
    }
}
