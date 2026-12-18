describe("Origin Crow - Flujo end-to-end de autenticación", () => {
  const apiUrl = Cypress.env("apiUrl");
  const timestamp = Date.now();

  const user = {
    nombre: "Cliente E2E",
    correo: `cliente.e2e.${timestamp}@origincrow.com`,
    password: "Password123",
    fechaNacimiento: "2000-01-01",
    ubicacion: "Medellín"
  };

  it("Debe registrar un usuario y luego iniciar sesión correctamente", () => {
    cy.request({
      method: "POST",
      url: `${apiUrl}/api/auth/register`,
      anonymous: true,
      body: user
    }).then((response) => {
      expect(response.status).to.eq(200);
      expect(response.body.token).to.exist;
      expect(response.body.userId).to.exist;
      expect(response.body.nombre).to.eq(user.nombre);
      expect(response.body.correo).to.eq(user.correo);
      expect(response.body.rol).to.eq("CLIENTE");
    });

    cy.request({
      method: "POST",
      url: `${apiUrl}/api/auth/login`,
      anonymous: true,
      body: {
        correo: user.correo,
        password: user.password
      }
    }).then((response) => {
      expect(response.status).to.eq(200);
      expect(response.body.token).to.exist;
      expect(response.body.correo).to.eq(user.correo);
      expect(response.body.rol).to.eq("CLIENTE");
    });
  });

  it("Debe rechazar inicio de sesión con credenciales incorrectas", () => {
    cy.request({
      method: "POST",
      url: `${apiUrl}/api/auth/login`,
      anonymous: true,
      failOnStatusCode: false,
      body: {
        correo: `usuario.inexistente.${timestamp}@origincrow.com`,
        password: "PasswordIncorrecta"
      }
    }).then((response) => {
      expect(response.status).to.be.oneOf([400, 401, 403]);
    });
  });
});