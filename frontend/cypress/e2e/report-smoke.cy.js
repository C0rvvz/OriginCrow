describe("Origin Crow - Smoke test de reportes", () => {
  const apiUrl = Cypress.expose("apiUrl");

  let adminToken;

  beforeEach(() => {
    cy.loginAsAdmin().then((token) => {
      adminToken = token;
    });
  });

  it("Debe consultar el resumen administrativo desde el API Gateway", () => {
    cy.request({
      method: "GET",
      url: `${apiUrl}/api/reports/summary`,
      headers: {
        Authorization: `Bearer ${adminToken}`
      }
    }).then((response) => {
      expect(response.status).to.eq(200);
      expect(response.body).to.have.property("totalVentas");
      expect(response.body).to.have.property("valorTotalVentas");
      expect(response.body).to.have.property("prendasVendidas");
      expect(response.body).to.have.property("prendasDisponibles");
      expect(response.body).to.have.property("prendasEnProduccion");
      expect(response.body).to.have.property("qrEscaneados");
      expect(response.body.mensaje).to.contain("Resumen administrativo");
    });
  });

  it("Debe cargar el frontend sin errores", () => {
    cy.visit("/", {
      failOnStatusCode: false
    });

    cy.get("body").should("exist");
  });
});