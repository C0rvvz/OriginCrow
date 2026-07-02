describe("Origin Crow - Smoke test de reportes", () => {
  const apiUrl = Cypress.env("apiUrl");

  it("Debe consultar el resumen administrativo desde el API Gateway", () => {
    cy.request({
      method: "GET",
      url: `${apiUrl}/api/reports/summary`
    }).then((response) => {
      expect(response.status).to.eq(200);

      expect(response.body).to.have.property("totalVentas");
      expect(response.body).to.have.property("valorTotalVentas");
      expect(response.body).to.have.property("prendasVendidas");
      expect(response.body).to.have.property("prendasDisponibles");
      expect(response.body).to.have.property("prendasEnProduccion");
      expect(response.body).to.have.property("qrEscaneados");
      expect(response.body).to.have.property("mensaje");
    });
  });

  it("Debe cargar el dashboard del frontend", () => {
    cy.visit("/");

    cy.contains("Dashboard Administrativo").should("be.visible");
    cy.contains("Resumen general de Origin Crow").should("be.visible");
  });
});