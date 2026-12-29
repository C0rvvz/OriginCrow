describe("HU13 - Generar QR único para prenda individual", () => {
  const apiUrl = Cypress.expose("apiUrl");

  it("debe generar un QR único para una prenda, consultarlo públicamente y bloquear duplicados", () => {
    const timestamp = Date.now();

    let collectionId;
    let designId;
    let productId;
    let productionBatchId;
    let garmentUnitId;
    let qrToken;

    cy.request({
      method: "POST",
      url: `${apiUrl}/api/collections`,
      body: {
        nombre: `Colección HU13 ${timestamp}`,
        descripcion: "Colección para probar generación de QR",
        fechaLanzamiento: "2026-07-01T00:00:00",
        limiteUnidades: 100
      }
    }).then((response) => {
      expect([200, 201]).to.include(response.status);
      collectionId = response.body.id;

      return cy.request({
        method: "POST",
        url: `${apiUrl}/api/designs`,
        body: {
          nombre: `Diseño HU13 ${timestamp}`,
          descripcion: "Diseño para probar QR",
          imagenUrl: "https://example.com/diseno-hu13.png",
          colorPrincipal: "Negro",
          collectionId
        }
      });
    }).then((response) => {
      expect([200, 201]).to.include(response.status);
      designId = response.body.id;

      return cy.request({
        method: "POST",
        url: `${apiUrl}/api/products`,
        body: {
          nombre: `Producto HU13 ${timestamp}`,
          descripcion: "Producto para probar QR único",
          categoria: "Camiseta",
          precio: 120000,
          limiteUnidades: 5,
          collectionId,
          designId
        }
      });
    }).then((response) => {
      expect([200, 201]).to.include(response.status);
      productId = response.body.id;

      return cy.request({
        method: "POST",
        url: `${apiUrl}/api/production-batches`,
        body: {
          productId,
          collectionId,
          designId,
          responsable: "Operario de producción",
          observaciones: "Lote para prueba HU13",
          items: [
            {
              talla: "M",
              color: "Negro",
              cantidad: 1
            }
          ]
        }
      });
    }).then((response) => {
      expect([200, 201]).to.include(response.status);
      productionBatchId = response.body.id;

      return cy.request({
        method: "GET",
        url: `${apiUrl}/api/garment-units/production-batch/${productionBatchId}`
      });
    }).then((response) => {
      expect(response.status).to.eq(200);
      expect(response.body).to.have.length(1);

      garmentUnitId = response.body[0].id;

      expect(response.body[0].productionBatchId).to.eq(productionBatchId);
      expect(response.body[0].estadoProduccion).to.eq("CREADA");

      return cy.request({
        method: "POST",
        url: `${apiUrl}/api/qr-tokens`,
        body: {
          garmentUnitId
        }
      });
    }).then((response) => {
      expect([200, 201]).to.include(response.status);
      expect(response.body.id).to.exist;
      expect(response.body.garmentUnitId).to.eq(garmentUnitId);
      expect(response.body.estado).to.eq("ACTIVO");
      expect(response.body.token).to.exist;
      expect(response.body.cantidadEscaneos).to.eq(0);

      qrToken = response.body.token;

      return cy.request({
        method: "GET",
        url: `${apiUrl}/api/public/qr/${qrToken}`
      });
    }).then((response) => {
      expect(response.status).to.eq(200);
      expect(response.body.token).to.eq(qrToken);
      expect(response.body.garmentUnitId).to.eq(garmentUnitId);
      expect(response.body.cantidadEscaneos).to.be.greaterThan(0);

      return cy.request({
        method: "POST",
        url: `${apiUrl}/api/qr-tokens`,
        failOnStatusCode: false,
        body: {
          garmentUnitId
        }
      });
    }).then((response) => {
      expect(response.status).to.eq(400);
      expect(response.body.mensaje).to.contain("La prenda ya tiene un código QR asignado");
    });
  });
});