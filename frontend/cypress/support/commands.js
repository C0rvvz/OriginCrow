/**
 * Comandos personalizados de Origin Crow.
 *
 * Desde la Parte 1 (seguridad) el API Gateway exige token en las rutas internas.
 * Para no repetir el login en cada prueba:
 *  - support/e2e.js inicia sesión como administrador antes de cada archivo de pruebas.
 *  - cy.request agrega ese token automáticamente a las llamadas al API.
 *
 * Funciona con todas las formas: cy.request(url), cy.request(method, url, body) y cy.request({ ... }).
 *
 * Opciones extra de cy.request:
 *  - anonymous: true  -> envía la petición SIN token (para probar 401 o rutas públicas).
 *  - Si la prueba manda su propio header Authorization, se respeta el suyo.
 */

Cypress.Commands.add("loginAsAdmin", () => {
  const apiUrl = Cypress.expose("apiUrl");

  // Las credenciales vienen de cypress.env.json (no se sube a GitHub) y se leen con cy.env,
  // que no las deja expuestas en el navegador.
  return cy
    .env(["adminEmail", "adminPassword"])
    .then(({ adminEmail, adminPassword }) =>
      cy.request({
        method: "POST",
        url: `${apiUrl}/api/auth/login`,
        anonymous: true,
        log: false,
        body: { correo: adminEmail, password: adminPassword }
      })
    )
    .then((response) => {
      expect(response.status, "login del administrador de pruebas").to.eq(200);
      Cypress.expose("adminToken", response.body.token);
      return response.body.token;
    });
});

/**
 * Registra un cliente y confirma su correo, como haría la persona con el enlace del correo.
 * Sin Brevo configurado (BREVO_API_KEY vacío) auth-service escribe el enlace en su registro,
 * así que se lee con "docker logs". Devuelve la sesión del cliente ({ token, userId, nombre, correo, rol }).
 * Nombre del contenedor: expose.authContainer en cypress.config.js (por defecto "auth-service").
 */
const escaparRegex = (t) => t.replace(/[.*+?^${}()|[\]\\]/g, "\\$&");

function tokenDeVerificacion(correo, contenedor, intentos) {
  return cy.exec(`docker logs --since 15m ${contenedor}`, { log: false, failOnNonZeroExit: false, timeout: 30000 })
    .then(({ stdout, stderr }) => {
      const registro = `${stdout}\n${stderr}`;
      const patron = new RegExp(escaparRegex(correo.toLowerCase()) + "[\\s\\S]*?verificar-correo\\?token=([\\w-]+)", "g");
      const hallados = [...registro.matchAll(patron)];
      if (hallados.length) return hallados[hallados.length - 1][1];
      if (intentos <= 0) {
        throw new Error(`No encontré el correo de confirmación de ${correo} en "docker logs ${contenedor}". `
          + "Revisa que el backend corra en Docker y que BREVO_API_KEY esté vacío en el .env.");
      }
      return cy.wait(700, { log: false }).then(() => tokenDeVerificacion(correo, contenedor, intentos - 1));
    });
}

Cypress.Commands.add("registrarCliente", (datos) => {
  const apiUrl = Cypress.expose("apiUrl");
  const contenedor = Cypress.expose("authContainer") || "auth-service";
  return cy.request({ method: "POST", url: `${apiUrl}/api/auth/register`, anonymous: true, body: datos })
    .then((r) => {
      expect(r.status, "registro").to.eq(201);
      expect(r.body.verificacion, "queda pendiente de confirmar el correo").to.eq("PENDIENTE");
    })
    .then(() => tokenDeVerificacion(datos.correo, contenedor, 12))
    .then((token) => cy.request({ method: "POST", url: `${apiUrl}/api/auth/email/verify`, anonymous: true, body: { token } }))
    .then((r) => {
      expect(r.status, "confirmar el correo").to.eq(200);
      return r.body;
    });
});

const METHODS = ["GET", "POST", "PUT", "PATCH", "DELETE", "HEAD", "OPTIONS"];

/** Convierte cualquier forma de cy.request (url | method,url | method,url,body | url,body) en un objeto. */
const toOptions = (args) => {
  if (args.length === 1 && typeof args[0] === "object") {
    return { ...args[0] };
  }

  if (METHODS.includes(String(args[0]).toUpperCase()) && args.length >= 2) {
    return { method: args[0], url: args[1], ...(args.length > 2 ? { body: args[2] } : {}) };
  }

  return { url: args[0], ...(args.length > 1 ? { body: args[1] } : {}) };
};

Cypress.Commands.overwrite("request", (originalFn, ...args) => {
  const { anonymous, ...options } = toOptions(args);
  const apiUrl = Cypress.expose("apiUrl");
  const token = Cypress.expose("adminToken");
  const headers = { ...(options.headers || {}) };
  const hasAuthorization = Object.keys(headers).some(
    (name) => name.toLowerCase() === "authorization"
  );
  const isApiCall = typeof options.url === "string" && options.url.startsWith(apiUrl);

  if (!anonymous && !hasAuthorization && isApiCall && token) {
    headers.Authorization = `Bearer ${token}`;
  }

  return originalFn({ ...options, headers });
});
