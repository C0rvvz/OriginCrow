describe("HU19 - Bloquear acceso no autorizado desde el API Gateway", () => {
  const apiUrl = Cypress.env("apiUrl");
  const timestamp = Date.now();
  let clienteToken;
  let clienteId;

  before(() => {
    cy.request({
      method: "POST",
      url: `${apiUrl}/api/auth/register`,
      anonymous: true,
      body: {
        nombre: "Cliente Seguridad",
        correo: `cliente.seguridad.${timestamp}@origincrow.com`,
        password: "Password123",
        ubicacion: "Medellín"
      }
    }).then((response) => {
      expect(response.status).to.eq(200);
      clienteToken = response.body.token;
      clienteId = response.body.userId;
    });
  });

  it("El catálogo y la ficha pública se consultan sin iniciar sesión", () => {
    cy.request({ method: "GET", url: `${apiUrl}/api/products`, anonymous: true })
      .its("status")
      .should("eq", 200);
  });

  it("Sin token no se puede crear una colección (401)", () => {
    cy.request({
      method: "POST",
      url: `${apiUrl}/api/collections`,
      anonymous: true,
      failOnStatusCode: false,
      body: { nombre: "No autorizada", limiteUnidades: 10 }
    }).its("status").should("eq", 401);
  });

  it("Un cliente no puede entrar a producción, inventario ni reportes (403)", () => {
    const rutasInternas = [
      "/api/garment-units",
      "/api/production-steps",
      "/api/inventory-movements",
      "/api/reports/summary",
      "/api/auth/users"
    ];

    rutasInternas.forEach((ruta) => {
      cy.request({
        method: "GET",
        url: `${apiUrl}${ruta}`,
        headers: { Authorization: `Bearer ${clienteToken}` },
        failOnStatusCode: false
      }).its("status").should("eq", 403);
    });
  });

  it("Falsificar la cabecera X-User-Role no da permisos", () => {
    cy.request({
      method: "GET",
      url: `${apiUrl}/api/garment-units`,
      headers: {
        Authorization: `Bearer ${clienteToken}`,
        "X-User-Role": "ADMINISTRADOR"
      },
      failOnStatusCode: false
    }).its("status").should("eq", 403);
  });

  it("Un cliente consulta sus propias compras pero no las de otro", () => {
    cy.request({
      method: "GET",
      url: `${apiUrl}/api/sales/customer/${clienteId}`,
      headers: { Authorization: `Bearer ${clienteToken}` }
    }).its("status").should("eq", 200);

    cy.request({
      method: "GET",
      url: `${apiUrl}/api/sales/customer/${clienteId + 1000}`,
      headers: { Authorization: `Bearer ${clienteToken}` },
      failOnStatusCode: false
    }).its("status").should("eq", 403);
  });

  it("Después del logout el token deja de servir", () => {
    cy.request({
      method: "POST",
      url: `${apiUrl}/api/auth/logout`,
      headers: { Authorization: `Bearer ${clienteToken}` }
    }).its("status").should("eq", 200);

    cy.request({
      method: "GET",
      url: `${apiUrl}/api/auth/me`,
      headers: { Authorization: `Bearer ${clienteToken}` },
      failOnStatusCode: false
    }).its("status").should("eq", 401);
  });
});
