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
  const apiUrl = Cypress.env("apiUrl");

  return cy
    .request({
      method: "POST",
      url: `${apiUrl}/api/auth/login`,
      anonymous: true,
      body: {
        correo: Cypress.env("adminEmail"),
        password: Cypress.env("adminPassword")
      }
    })
    .then((response) => {
      expect(response.status, "login del administrador de pruebas").to.eq(200);
      Cypress.env("adminToken", response.body.token);
      return response.body.token;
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
  const apiUrl = Cypress.env("apiUrl");
  const token = Cypress.env("adminToken");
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
