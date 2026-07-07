describe("Origin Crow - Flujo principal end-to-end", () => {
  const apiUrl = Cypress.env("apiUrl");
  const timestamp = Date.now();

  let collectionId;
  let designId;
  let productId;
  let garmentUnitId;
  let qrToken;
  let productionStepId;
  let adminToken;

  it("Debe completar el flujo: catálogo, prenda, QR, producción, inventario, venta y reporte", () => {
    cy.request({
      method: "POST",
      url: `${apiUrl}/api/collections`,
      body: {
        nombre: `Colección E2E ${timestamp}`,
        descripcion: "Colección creada desde prueba end-to-end",
        fechaLanzamiento: "2026-07-01T00:00:00",
        limiteUnidades: 100
      }
    }).then((response) => {
      expect(response.status).to.eq(200);
      expect(response.body.id).to.exist;
      expect(response.body.nombre).to.eq(`Colección E2E ${timestamp}`);
      expect(response.body.limiteUnidades).to.eq(100);
      expect(response.body.estado).to.eq("ACTIVA");

      collectionId = response.body.id;
    });

    cy.then(() => {
      cy.request({
        method: "POST",
        url: `${apiUrl}/api/designs`,
        body: {
          nombre: `Diseño E2E ${timestamp}`,
          descripcion: "Diseño creado desde prueba end-to-end",
          imagenUrl: "https://storage.origincrow.com/designs/e2e.png",
          colorPrincipal: "Vinotinto",
          collectionId: collectionId
        }
      }).then((response) => {
        expect(response.status).to.eq(200);
        expect(response.body.id).to.exist;
        expect(response.body.collectionId).to.eq(collectionId);
        expect(response.body.estado).to.eq("ACTIVO");

        designId = response.body.id;
      });
    });

    cy.then(() => {
      cy.request({
        method: "POST",
        url: `${apiUrl}/api/products`,
        body: {
          nombre: `Camiseta E2E ${timestamp}`,
          descripcion: "Producto creado desde prueba end-to-end",
          categoria: "Camiseta",
          precio: 120000,
          limiteUnidades: 100,
          collectionId: collectionId,
          designId: designId
        }
      }).then((response) => {
        expect(response.status).to.eq(200);
        expect(response.body.id).to.exist;
        expect(response.body.collectionId).to.eq(collectionId);
        expect(response.body.designId).to.eq(designId);
        expect(response.body.limiteUnidades).to.eq(100);
        expect(response.body.estado).to.eq("ACTIVO");

        productId = response.body.id;
      });
    });

    cy.then(() => {
      cy.request({
        method: "POST",
        url: `${apiUrl}/api/garment-units`,
        body: {
          productId: productId,
          collectionId: collectionId,
          designId: designId,
          numeroEdicion: 1,
          talla: "M",
          color: "Vinotinto",
          ubicacionActual: "BODEGA"
        }
      }).then((response) => {
        expect(response.status).to.eq(200);
        expect(response.body.id).to.exist;
        expect(response.body.productId).to.eq(productId);
        expect(response.body.collectionId).to.eq(collectionId);
        expect(response.body.designId).to.eq(designId);
        expect(response.body.estadoProduccion).to.eq("CREADA");
        expect(response.body.estadoComercial).to.eq("NO_DISPONIBLE");
        expect(response.body.ubicacionActual).to.eq("BODEGA");

        garmentUnitId = response.body.id;
      });
    });

    cy.then(() => {
      cy.request({
        method: "POST",
        url: `${apiUrl}/api/qr-tokens`,
        body: {
          garmentUnitId: garmentUnitId
        }
      }).then((response) => {
        expect(response.status).to.eq(200);
        expect(response.body.id).to.exist;
        expect(response.body.garmentUnitId).to.eq(garmentUnitId);
        expect(response.body.estado).to.eq("ACTIVO");
        expect(response.body.token).to.contain("OC-2026");
        expect(response.body.cantidadEscaneos).to.eq(0);

        qrToken = response.body.token;
      });
    });

    cy.then(() => {
      cy.request({
        method: "GET",
        url: `${apiUrl}/api/public/qr/${qrToken}`
      }).then((response) => {
        expect(response.status).to.eq(200);
        expect(response.body.token).to.eq(qrToken);
        expect(response.body.garmentUnitId).to.eq(garmentUnitId);
        expect(response.body.cantidadEscaneos).to.be.greaterThan(0);
      });
    });

    cy.then(() => {
      cy.request({
        method: "POST",
        url: `${apiUrl}/api/production-steps`,
        body: {
          garmentUnitId: garmentUnitId,
          nombrePaso: `ESTAMPADO_E2E_${timestamp}`,
          observacion: "Paso de producción creado desde prueba end-to-end",
          responsableId: 1
        }
      }).then((response) => {
        expect(response.status).to.eq(200);
        expect(response.body.id).to.exist;
        expect(response.body.garmentUnitId).to.eq(garmentUnitId);
        expect(response.body.estado).to.eq("PENDIENTE");

        productionStepId = response.body.id;
      });
    });

    cy.then(() => {
      cy.request({
        method: "PATCH",
        url: `${apiUrl}/api/production-steps/${productionStepId}/complete`,
        body: {
          observacion: "Paso completado desde prueba end-to-end",
          responsableId: 1
        }
      }).then((response) => {
        expect(response.status).to.eq(200);
        expect(response.body.id).to.eq(productionStepId);
        expect(response.body.estado).to.eq("COMPLETADO");
        expect(response.body.fechaCompletado).to.exist;
      });
    });

    cy.then(() => {
      cy.request({
        method: "POST",
        url: `${apiUrl}/api/inventory-movements`,
        body: {
          garmentUnitId: garmentUnitId,
          tipoMovimiento: "TRASLADO",
          ubicacionOrigen: "BODEGA",
          ubicacionDestino: "TIENDA_FISICA",
          estadoInventario: "DISPONIBLE",
          responsableId: 1,
          observacion: "Movimiento creado desde prueba end-to-end"
        }
      }).then((response) => {
        expect(response.status).to.eq(200);
        expect(response.body.garmentUnitId).to.eq(garmentUnitId);
        expect(response.body.tipoMovimiento).to.eq("TRASLADO");
        expect(response.body.estadoInventario).to.eq("DISPONIBLE");
        expect(response.body.ubicacionDestino).to.eq("TIENDA_FISICA");
      });
    });

    cy.then(() => {
      cy.request({
        method: "PATCH",
        url: `${apiUrl}/api/garment-units/${garmentUnitId}/status`,
        body: {
          estadoProduccion: "APROBADA",
          estadoComercial: "DISPONIBLE",
          ubicacionActual: "TIENDA_FISICA"
        }
      }).then((response) => {
        expect(response.status).to.eq(200);
        expect(response.body.estadoProduccion).to.eq("APROBADA");
        expect(response.body.estadoComercial).to.eq("DISPONIBLE");
        expect(response.body.ubicacionActual).to.eq("TIENDA_FISICA");
      });
    });

    cy.then(() => {
      cy.request({
        method: "POST",
        url: `${apiUrl}/api/sales`,
        body: {
          garmentUnitId: garmentUnitId,
          customerId: 1,
          canalVenta: "TIENDA_FISICA",
          metodoPago: "EFECTIVO",
          estadoPago: "APROBADO",
          total: 120000,
          observacion: "Venta creada desde prueba end-to-end"
        }
      }).then((response) => {
        expect(response.status).to.eq(200);
        expect(response.body.garmentUnitId).to.eq(garmentUnitId);
        expect(response.body.estadoPago).to.eq("APROBADO");
        expect(response.body.total).to.eq(120000);
      });
    });

    cy.then(() => {
      cy.request({
        method: "POST",
        url: `${apiUrl}/api/auth/login`,
        body: {
          correo: Cypress.env("adminEmail"),
          password: Cypress.env("adminPassword")
        }
      }).then((response) => {
        expect(response.status).to.eq(200);
        expect(response.body.token).to.exist;

        adminToken = response.body.token;
      });
    });

    cy.then(() => {
      cy.request({
        method: "GET",
        url: `${apiUrl}/api/reports/summary`,
        headers: {
          Authorization: `Bearer ${adminToken}`
        }
      }).then((response) => {
        expect(response.status).to.eq(200);
        expect(response.body.totalVentas).to.be.greaterThan(0);
        expect(response.body.valorTotalVentas).to.be.greaterThan(0);
        expect(response.body.prendasVendidas).to.be.greaterThan(0);
        expect(response.body.prendasDisponibles).to.be.greaterThan(0);
        expect(response.body.qrEscaneados).to.be.greaterThan(0);
        expect(response.body.mensaje).to.contain("Resumen administrativo");
      });
    });
  });
});