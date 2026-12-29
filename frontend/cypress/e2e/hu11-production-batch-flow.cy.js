describe("HU11 - Crear lote de producción", () => {
  const apiUrl = Cypress.expose("apiUrl");

  it("debe crear un lote de producción, generar prendas y bloquear si supera el límite del producto", () => {
    const timestamp = Date.now();

    let collectionId;
    let designId;
    let productId;

    cy.request({
      method: "POST",
      url: `${apiUrl}/api/collections`,
      body: {
        nombre: `Colección HU11 ${timestamp}`,
        descripcion: "Colección creada para probar lotes de producción",
        fechaLanzamiento: "2026-07-01T00:00:00",
        limiteUnidades: 100
      }
    }).then((response) => {
      expect([200, 201]).to.include(response.status);
      expect(response.body.id).to.exist;
      expect(response.body.limiteUnidades).to.eq(100);

      collectionId = response.body.id;

      return cy.request({
        method: "POST",
        url: `${apiUrl}/api/designs`,
        body: {
          nombre: `Diseño HU11 ${timestamp}`,
          descripcion: "Diseño creado para lote de producción",
          imagenUrl: "https://example.com/diseno-hu11.png",
          colorPrincipal: "Negro",
          collectionId
        }
      });
    }).then((response) => {
      expect([200, 201]).to.include(response.status);
      expect(response.body.id).to.exist;
      expect(response.body.collectionId).to.eq(collectionId);

      designId = response.body.id;

      return cy.request({
        method: "POST",
        url: `${apiUrl}/api/products`,
        body: {
          nombre: `Camiseta HU11 ${timestamp}`,
          descripcion: "Producto con límite propio para lote de producción",
          categoria: "Camiseta",
          precio: 120000,
          limiteUnidades: 5,
          collectionId,
          designId
        }
      });
    }).then((response) => {
      expect([200, 201]).to.include(response.status);
      expect(response.body.id).to.exist;
      expect(response.body.collectionId).to.eq(collectionId);
      expect(response.body.designId).to.eq(designId);
      expect(response.body.limiteUnidades).to.eq(5);

      productId = response.body.id;

      return cy.request({
        method: "POST",
        url: `${apiUrl}/api/production-batches`,
        body: {
          productId,
          collectionId,
          designId,
          responsable: "Operario de producción",
          observaciones: "Lote E2E dentro del límite del producto",
          items: [
            {
              talla: "M",
              color: "Negro",
              cantidad: 3
            },
            {
              talla: "L",
              color: "Negro",
              cantidad: 2
            }
          ]
        }
      });
    }).then((response) => {
      expect([200, 201]).to.include(response.status);
      expect(response.body.id).to.exist;
      expect(response.body.productId).to.eq(productId);
      expect(response.body.collectionId).to.eq(collectionId);
      expect(response.body.designId).to.eq(designId);
      expect(response.body.cantidadTotal).to.eq(5);
      expect(response.body.estado).to.eq("CREADO");
      expect(response.body.items).to.have.length(2);

      return cy.request({
        method: "GET",
        url: `${apiUrl}/api/garment-units/product/${productId}`
      });
    }).then((response) => {
      expect(response.status).to.eq(200);
      expect(response.body).to.have.length(5);

      response.body.forEach((garment) => {
        expect(garment.productId).to.eq(productId);
        expect(garment.collectionId).to.eq(collectionId);
        expect(garment.designId).to.eq(designId);
      });

      return cy.request({
        method: "POST",
        url: `${apiUrl}/api/production-batches`,
        failOnStatusCode: false,
        body: {
          productId,
          collectionId,
          designId,
          responsable: "Operario de producción",
          observaciones: "Intento superar límite del producto",
          items: [
            {
              talla: "XL",
              color: "Negro",
              cantidad: 1
            }
          ]
        }
      });
    }).then((response) => {
      expect(response.status).to.eq(400);
      expect(response.body.mensaje).to.contain(
        "No se puede crear el lote porque supera el límite de unidades del producto"
      );
    });
  });
});