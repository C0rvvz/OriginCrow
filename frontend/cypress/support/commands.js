/**
 * Comandos personalizados de Origin Crow.
 *
 * Desde la Parte 1 (seguridad) el API Gateway exige token en las rutas internas.
 * Para no repetir el login en cada prueba:
 *  - support/e2e.js inicia sesión como administrador antes de cada archivo de pruebas.
 *  - cy.request agrega ese token automáticamente a las llamadas al API.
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

Cypress.Commands.overwrite("request", (originalFn, ...args) => {
  if (args.length !== 1 || typeof args[0] !== "object") {
    return originalFn(...args);
  }

  const { anonymous, ...options } = args[0];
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
