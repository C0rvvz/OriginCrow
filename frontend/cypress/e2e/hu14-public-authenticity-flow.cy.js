describe("HU14 - Consultar autenticidad pública por QR", () => {
  const apiUrl = Cypress.expose("apiUrl");

  it("debe consultar la autenticidad y trazabilidad pública de una prenda por QR", () => {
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
        nombre: `Colección HU14 ${timestamp}`,
        descripcion: "Colección para probar autenticidad pública",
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
          nombre: `Diseño HU14 ${timestamp}`,
          descripcion: "Diseño para prueba de autenticidad",
          imagenUrl: "https://example.com/diseno-hu14.png",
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
          nombre: `Producto HU14 ${timestamp}`,
          descripcion: "Producto para prueba pública de QR",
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
          observaciones: "Lote para prueba HU14",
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

      expect(response.body[0].productId).to.eq(productId);
      expect(response.body[0].collectionId).to.eq(collectionId);
      expect(response.body[0].designId).to.eq(designId);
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
      expect(response.body.garmentUnitId).to.eq(garmentUnitId);
      expect(response.body.token).to.exist;

      qrToken = response.body.token;

      return cy.request({
        method: "GET",
        url: `${apiUrl}/api/public/qr/${qrToken}/authenticity`
      });
    }).then((response) => {
      expect(response.status).to.eq(200);

      expect(response.body.autenticidad).to.eq("AUTENTICA");
      expect(response.body.mensaje).to.contain("Prenda auténtica");
      expect(response.body.token).to.eq(qrToken);
      expect(response.body.estadoQr).to.eq("ACTIVO");

      expect(response.body.garmentUnitId).to.eq(garmentUnitId);
      expect(response.body.productId).to.eq(productId);
      expect(response.body.collectionId).to.eq(collectionId);
      expect(response.body.designId).to.eq(designId);
      expect(response.body.productionBatchId).to.eq(productionBatchId);

      expect(response.body.numeroEdicion).to.eq(1);
      expect(response.body.talla).to.eq("M");
      expect(response.body.color).to.eq("Negro");
      expect(response.body.estadoProduccion).to.eq("CREADA");
      expect(response.body.estadoComercial).to.eq("NO_DISPONIBLE");

      expect(response.body.productoNombre).to.eq(`Producto HU14 ${timestamp}`);
      expect(response.body.productoCategoria).to.eq("Camiseta");
      expect(response.body.productoPrecio).to.eq(120000);
      expect(response.body.productoLimiteUnidades).to.eq(5);

      expect(response.body.coleccionNombre).to.eq(`Colección HU14 ${timestamp}`);
      expect(response.body.disenoNombre).to.eq(`Diseño HU14 ${timestamp}`);
      expect(response.body.disenoImagenUrl).to.eq("https://example.com/diseno-hu14.png");
      expect(response.body.disenoColorPrincipal).to.eq("Negro");

      expect(response.body.cantidadEscaneos).to.be.greaterThan(0);
    });
  });
});