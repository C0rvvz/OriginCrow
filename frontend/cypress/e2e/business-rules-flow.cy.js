describe("Parte 2 - Reglas de negocio entre servicios (HU14, HU15, HU16, HU17)", () => {
  const apiUrl = Cypress.expose("apiUrl");
  const timestamp = Date.now();

  let collectionId;
  let designId;
  let productId;
  let garmentUnitId;

  const expectError = (request, status, mensaje) =>
    cy.request({ ...request, failOnStatusCode: false }).then((response) => {
      expect(response.status).to.eq(status);
      if (mensaje) {
        expect(response.body.mensaje).to.contain(mensaje);
      }
    });

  before(() => {
    cy.request("POST", `${apiUrl}/api/collections`, {
      nombre: `Colección Reglas ${timestamp}`,
      descripcion: "Colección para pruebas de reglas",
      fechaLanzamiento: "2027-01-01T00:00:00",
      limiteUnidades: 50
    }).then((response) => {
      collectionId = response.body.id;

      return cy.request("POST", `${apiUrl}/api/designs`, {
        nombre: `Diseño Reglas ${timestamp}`,
        descripcion: "Diseño de prueba",
        imagenUrl: "https://storage.origincrow.com/designs/reglas.png",
        colorPrincipal: "Vinotinto",
        collectionId
      });
    }).then((response) => {
      designId = response.body.id;

      return cy.request("POST", `${apiUrl}/api/products`, {
        nombre: `Camiseta Reglas ${timestamp}`,
        descripcion: "Producto de prueba",
        categoria: "Camiseta",
        precio: 120000,
        limiteUnidades: 50,
        collectionId,
        designId
      });
    }).then((response) => {
      productId = response.body.id;

      return cy.request("POST", `${apiUrl}/api/garment-units`, {
        productId,
        collectionId,
        designId,
        numeroEdicion: 1,
        talla: "L",
        color: "Negro",
        ubicacionActual: "PRODUCCION"
      });
    }).then((response) => {
      garmentUnitId = response.body.id;
    });
  });

  it("No se puede vender ni poner disponible una prenda sin aprobar", () => {
    expectError({
      method: "POST",
      url: `${apiUrl}/api/sales`,
      body: {
        garmentUnitId,
        canalVenta: "TIENDA_FISICA",
        metodoPago: "EFECTIVO",
        estadoPago: "APROBADO",
        total: 120000
      }
    }, 400, "no está disponible");

    expectError({
      method: "POST",
      url: `${apiUrl}/api/inventory-movements`,
      body: {
        garmentUnitId,
        tipoMovimiento: "TRASLADO",
        ubicacionDestino: "TIENDA_FISICA",
        estadoInventario: "DISPONIBLE"
      }
    }, 400, "control de calidad");
  });

  it("No se puede finalizar producción sin pasos ni con pasos obligatorios pendientes", () => {
    expectError({
      method: "POST",
      url: `${apiUrl}/api/production-steps/garment-unit/${garmentUnitId}/finish`
    }, 400, "no tiene pasos");

    cy.request("POST", `${apiUrl}/api/production-steps`, {
      garmentUnitId,
      nombrePaso: "ESTAMPADO"
    });

    cy.request("POST", `${apiUrl}/api/production-steps`, {
      garmentUnitId,
      nombrePaso: "EMPAQUE_REGALO",
      obligatorio: false
    });

    expectError({
      method: "POST",
      url: `${apiUrl}/api/production-steps/garment-unit/${garmentUnitId}/finish`
    }, 400, "ESTAMPADO");
  });

  it("Calidad solo revisa prendas que terminaron producción", () => {
    expectError({
      method: "POST",
      url: `${apiUrl}/api/quality-reviews`,
      body: {
        garmentUnitId,
        tallaCorrecta: true,
        colorCorrecto: true,
        disenoCorrecto: true,
        estampadoCorrecto: true,
        acabadoCorrecto: true,
        qrFunciona: true
      }
    }, 400, "Finalice primero");
  });

  it("Rechazar exige observación y la prenda puede corregirse y aprobarse", () => {
    cy.request(`${apiUrl}/api/production-steps/garment-unit/${garmentUnitId}`).then((response) => {
      const estampado = response.body.find((step) => step.nombrePaso === "ESTAMPADO");
      return cy.request("PATCH", `${apiUrl}/api/production-steps/${estampado.id}/complete`, {});
    });

    cy.request("POST", `${apiUrl}/api/production-steps/garment-unit/${garmentUnitId}/finish`)
      .its("body.estadoProduccion")
      .should("eq", "EN_CALIDAD");

    const rechazo = {
      garmentUnitId,
      tallaCorrecta: true,
      colorCorrecto: true,
      disenoCorrecto: true,
      estampadoCorrecto: false,
      acabadoCorrecto: true,
      qrFunciona: true
    };

    expectError({ method: "POST", url: `${apiUrl}/api/quality-reviews`, body: rechazo }, 400, "observación");

    cy.request("POST", `${apiUrl}/api/quality-reviews`, { ...rechazo, observacion: "Estampado corrido" })
      .its("body.resultado")
      .should("eq", "RECHAZADA");

    // Corrección: vuelve a producción y a calidad
    cy.request("POST", `${apiUrl}/api/production-steps/garment-unit/${garmentUnitId}/finish`)
      .its("body.estadoProduccion")
      .should("eq", "EN_CALIDAD");

    cy.request("POST", `${apiUrl}/api/quality-reviews`, { ...rechazo, estampadoCorrecto: true })
      .its("body.resultado")
      .should("eq", "APROBADA");

    cy.request(`${apiUrl}/api/quality-reviews/garment-unit/${garmentUnitId}`)
      .its("body")
      .should("have.length", 2);
  });

  it("El movimiento valida el origen real y la venta exige la prenda en tienda", () => {
    expectError({
      method: "POST",
      url: `${apiUrl}/api/inventory-movements`,
      body: {
        garmentUnitId,
        tipoMovimiento: "TRASLADO",
        ubicacionOrigen: "TIENDA_FISICA",
        ubicacionDestino: "BODEGA",
        estadoInventario: "DISPONIBLE"
      }
    }, 400, "La prenda está en PRODUCCION");

    cy.request("POST", `${apiUrl}/api/inventory-movements`, {
      garmentUnitId,
      tipoMovimiento: "ENTRADA",
      ubicacionDestino: "BODEGA",
      estadoInventario: "DISPONIBLE"
    }).its("body.ubicacionOrigen").should("eq", "PRODUCCION");

    expectError({
      method: "POST",
      url: `${apiUrl}/api/sales`,
      body: {
        garmentUnitId,
        canalVenta: "TIENDA_FISICA",
        metodoPago: "EFECTIVO",
        estadoPago: "APROBADO",
        total: 120000
      }
    }, 400, "debe estar en TIENDA_FISICA");
  });

  it("Las rutas internas de venta de prendas no se exponen por el gateway", () => {
    expectError({
      method: "POST",
      url: `${apiUrl}/api/garment-units/${garmentUnitId}/sell`,
      body: { canalVenta: "TIENDA_FISICA" }
    }, 403);
  });

  it("Un JSON mal formado responde 400, no 500", () => {
    cy.request({
      method: "POST",
      url: `${apiUrl}/api/collections`,
      headers: { "Content-Type": "application/json" },
      body: "{nombre:",
      failOnStatusCode: false
    }).its("status").should("eq", 400);
  });
});
