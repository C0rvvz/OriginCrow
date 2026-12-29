describe("Origin Crow - Flujo end-to-end de autenticación", () => {
  const apiUrl = Cypress.expose("apiUrl");
  const timestamp = Date.now();

  const user = {
    nombre: "Cliente E2E",
    correo: `cliente.e2e.${timestamp}@origincrow.com`,
    password: "Password123",
    fechaNacimiento: "2000-01-01",
    ubicacion: "Medellín"
  };

  it("Debe registrar un usuario y luego iniciar sesión correctamente", () => {
    // Desde la verificación de correo: el registro no inicia sesión hasta confirmar el correo
    cy.request({
      method: "POST",
      url: `${apiUrl}/api/auth/register`,
      anonymous: true,
      failOnStatusCode: false,
      body: { ...user, correo: `sinconfirmar.${timestamp}@origincrow.com` }
    }).then((response) => {
      expect(response.status).to.eq(201);
      expect(response.body.verificacion).to.eq("PENDIENTE");
      expect(response.body.token).to.be.undefined;
      return cy.request({
        method: "POST",
        url: `${apiUrl}/api/auth/login`,
        anonymous: true,
        failOnStatusCode: false,
        body: { correo: `sinconfirmar.${timestamp}@origincrow.com`, password: user.password }
      });
    }).then((response) => {
      expect(response.status, "sin confirmar el correo no entra").to.eq(403);
      expect(response.body.codigo).to.eq("CORREO_SIN_VERIFICAR");
    });

    cy.registrarCliente(user).then((sesion) => {
      expect(sesion.token).to.exist;
      expect(sesion.userId).to.exist;
      expect(sesion.nombre).to.eq(user.nombre);
      expect(sesion.correo).to.eq(user.correo);
      expect(sesion.rol).to.eq("CLIENTE");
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