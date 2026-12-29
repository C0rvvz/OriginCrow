/**
 * Parte 6 · Lo que queda publicado con el túnel: la tienda compilada en nginx (servicio "web").
 * Necesita el proyecto levantado con Docker (docker compose up -d web); no necesita el túnel.
 */
describe("Parte 6 - Publicación (nginx delante del API)", () => {
  const webUrl = Cypress.expose("webUrl");
  const visitante = () => `203.0.113.${Math.floor(Math.random() * 200) + 1}`;

  it("Sirve la app de React en cualquier ruta, con cabeceras de seguridad", () => {
    ["/", "/prenda/cualquiera", "/admin/estudio", "/ruta-que-no-existe"].forEach((ruta) => {
      cy.request({ url: `${webUrl}${ruta}`, anonymous: true }).then((r) => {
        expect(r.status).to.eq(200);
        expect(r.body).to.contain('<div id="root">');
        expect(r.headers["x-frame-options"]).to.eq("DENY");
        expect(r.headers["x-content-type-options"]).to.eq("nosniff");
        expect(r.headers["cache-control"]).to.contain("no-cache");
      });
    });
  });

  it("No publica rutas internas ni archivos ocultos", () => {
    ["/actuator/health", "/.env", "/.git/config", "/img/no-existe.webp"].forEach((ruta) => {
      cy.request({ url: `${webUrl}${ruta}`, anonymous: true, failOnStatusCode: false }).its("status").should("eq", 404);
    });
  });

  it("Reenvía el API en el mismo dominio, sin problemas de CORS", () => {
    cy.request({ url: `${webUrl}/api/products/active`, anonymous: true }).its("status").should("eq", 200);
    cy.env(["adminEmail", "adminPassword"]).then(({ adminEmail, adminPassword }) => {
      cy.request({
        method: "POST", url: `${webUrl}/api/auth/login`, anonymous: true, log: false,
        headers: { Origin: webUrl, "CF-Connecting-IP": visitante() },
        body: { correo: adminEmail, password: adminPassword }
      }).its("status").should("eq", 200);
    });
    // otro sitio no puede usar el API desde el navegador de un visitante
    cy.request({
      method: "POST", url: `${webUrl}/api/auth/login`, anonymous: true, failOnStatusCode: false,
      headers: { Origin: "https://sitio-ajeno.example", "CF-Connecting-IP": visitante() },
      body: { correo: "x@ejemplo.co", password: "no-importa-1" }
    }).its("status").should("eq", 403);
  });

  it("Frena a quien prueba muchas contraseñas seguidas", () => {
    const ip = visitante();
    // Un correo distinto en cada intento (como quien rocía contraseñas): así lo frena nginx por visitante
    // y no el bloqueo de 15 minutos por cuenta de auth-service, que es otro freno y responde otro mensaje.
    let n = 0;
    const intento = () => cy.request({
      method: "POST", url: `${webUrl}/api/auth/login`, anonymous: true, failOnStatusCode: false,
      headers: { "CF-Connecting-IP": ip }, body: { correo: `nadie.${Date.now()}.${n++}@ejemplo.co`, password: "incorrecta-1" }
    });
    // Permite 6 seguidos y luego 1 cada 6 s: si el backend contesta lento puede colarse alguno más,
    // así que se insiste hasta 15 veces y se exige que el freno aparezca.
    const hastaFrenar = (n) => intento().then((r) => {
      if (r.status === 429 || n <= 1) return r;
      return hastaFrenar(n - 1);
    });
    hastaFrenar(15).then((r) => {
      expect(r.status).to.eq(429);
      expect(r.body.mensaje).to.contain("Demasiados intentos");
    });
    // otro visitante no queda bloqueado
    cy.request({
      method: "POST", url: `${webUrl}/api/auth/login`, anonymous: true, failOnStatusCode: false,
      // de otro rango para que nunca coincida con la IP del primero (visitante() la elige al azar)
      headers: { "CF-Connecting-IP": `198.51.100.${Math.floor(Math.random() * 200) + 1}` },
      body: { correo: `otro.${Date.now()}@ejemplo.co`, password: "incorrecta-1" }
    }).then((r) => {
      expect(r.status, `otro visitante: ${JSON.stringify(r.body)}`).to.eq(401);
    });
  });
});
