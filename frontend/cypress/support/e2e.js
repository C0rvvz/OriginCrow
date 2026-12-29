import "./commands";

// Las pruebas de API inician sesión como administrador una vez por archivo.
// Las de interfaz (*-ui.cy.js) simulan el API con cy.intercept y no necesitan el backend.
if (!Cypress.spec.name.includes("-ui.")) {
  before(() => {
    cy.loginAsAdmin();
  });
}
