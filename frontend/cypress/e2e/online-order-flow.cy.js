describe("Parte 3 - Compra online en modo sandbox (pedidos, reserva y pago)", () => {
  const apiUrl = Cypress.env("apiUrl");
  const timestamp = Date.now();
  const PRECIO = 150000;

  let collectionId;
  let designId;
  let productId;
  let garmentA;
  let garmentB;
  let clienteToken;
  let otroClienteToken;
  let pedidoPagado;

  const asClient = (token, request) => ({
    ...request,
    headers: { ...(request.headers || {}), Authorization: `Bearer ${token}` }
  });

  const expectError = (request, status, mensaje) =>
    cy.request({ ...request, failOnStatusCode: false }).then((response) => {
      expect(response.status).to.eq(status);
      if (mensaje) {
        expect(response.body.mensaje).to.contain(mensaje);
      }
    });

  const datosEnvio = (garmentUnitIds) => ({
    garmentUnitIds,
    nombreDestinatario: "Cliente E2E",
    telefono: "3001234567",
    direccionEnvio: "Calle 10 # 20-30",
    ciudad: "Medellín",
    notas: "Prueba automática"
  });

  /** Crea una prenda y la lleva hasta DISPONIBLE en VENTA_ONLINE por el flujo real. */
  const prepararPrendaDisponible = (numeroEdicion) => {
    let garmentId;

    return cy
      .request("POST", `${apiUrl}/api/garment-units`, {
        productId,
        collectionId,
        designId,
        numeroEdicion,
        talla: "M",
        color: "Negro",
        ubicacionActual: "BODEGA"
      })
      .then((response) => {
        garmentId = response.body.id;
        return cy.request("POST", `${apiUrl}/api/production-steps`, {
          garmentUnitId: garmentId,
          nombrePaso: `ESTAMPADO_${timestamp}_${numeroEdicion}`,
          observacion: "Paso de prueba",
          responsableId: 1
        });
      })
      .then((response) =>
        cy.request("PATCH", `${apiUrl}/api/production-steps/${response.body.id}/complete`, {
          observacion: "Completado",
          responsableId: 1
        })
      )
      .then(() => cy.request("POST", `${apiUrl}/api/production-steps/garment-unit/${garmentId}/finish`))
      .then(() =>
        cy.request("POST", `${apiUrl}/api/quality-reviews`, {
          garmentUnitId: garmentId,
          tallaCorrecta: true,
          colorCorrecto: true,
          disenoCorrecto: true,
          estampadoCorrecto: true,
          acabadoCorrecto: true,
          qrFunciona: true
        })
      )
      .then(() =>
        cy.request("POST", `${apiUrl}/api/inventory-movements`, {
          garmentUnitId: garmentId,
          tipoMovimiento: "TRASLADO",
          ubicacionOrigen: "BODEGA",
          ubicacionDestino: "VENTA_ONLINE",
          estadoInventario: "DISPONIBLE",
          observacion: "Publicada en la tienda online"
        })
      )
      .then(() => garmentId);
  };

  const estadoPrenda = (garmentId) =>
    cy.request(`${apiUrl}/api/garment-units/${garmentId}`).then((response) => response.body);

  before(() => {
    cy.request("POST", `${apiUrl}/api/collections`, {
      nombre: `Colección Online ${timestamp}`,
      descripcion: "Colección para pruebas de la tienda online",
      fechaLanzamiento: "2027-01-01T00:00:00",
      limiteUnidades: 20
    })
      .then((response) => {
        collectionId = response.body.id;
        return cy.request("POST", `${apiUrl}/api/designs`, {
          nombre: `Diseño Online ${timestamp}`,
          descripcion: "Diseño de prueba",
          imagenUrl: "https://storage.origincrow.com/designs/online.png",
          colorPrincipal: "Negro",
          collectionId
        });
      })
      .then((response) => {
        designId = response.body.id;
        return cy.request("POST", `${apiUrl}/api/products`, {
          nombre: `Hoodie Online ${timestamp}`,
          descripcion: "Producto de prueba",
          categoria: "Hoodie",
          precio: PRECIO,
          limiteUnidades: 20,
          collectionId,
          designId
        });
      })
      .then((response) => {
        productId = response.body.id;
        return prepararPrendaDisponible(1);
      })
      .then((id) => {
        garmentA = id;
        return prepararPrendaDisponible(2);
      })
      .then((id) => {
        garmentB = id;
        return cy.request({
          method: "POST",
          url: `${apiUrl}/api/auth/register`,
          anonymous: true,
          body: { nombre: "Cliente E2E", correo: `cliente.${timestamp}@origincrow.test`, password: "ClaveCliente2026!" }
        });
      })
      .then((response) => {
        expect(response.body.rol).to.eq("CLIENTE");
        clienteToken = response.body.token;
        return cy.request({
          method: "POST",
          url: `${apiUrl}/api/auth/register`,
          anonymous: true,
          body: { nombre: "Otro Cliente", correo: `otro.${timestamp}@origincrow.test`, password: "ClaveOtro2026!" }
        });
      })
      .then((response) => {
        otroClienteToken = response.body.token;
      });
  });

  it("Pago aprobado: reserva la prenda, la vende y registra la venta online", () => {
    cy.request(asClient(clienteToken, { method: "POST", url: `${apiUrl}/api/orders`, body: datosEnvio([garmentA]) }))
      .then((response) => {
        expect(response.status).to.eq(201);
        expect(response.body.estado).to.eq("PENDIENTE_PAGO");
        expect(response.body.total).to.eq(PRECIO);
        expect(response.body.items[0].estadoReserva).to.eq("RESERVADA");
        expect(response.body.items[0].nombreProducto).to.eq(`Hoodie Online ${timestamp}`);
        pedidoPagado = response.body.id;
      });

    cy.then(() => estadoPrenda(garmentA)).its("estadoComercial").should("eq", "RESERVADA");

    // Nadie más puede comprar una prenda reservada
    cy.then(() =>
      expectError(
        asClient(otroClienteToken, { method: "POST", url: `${apiUrl}/api/orders`, body: datosEnvio([garmentA]) }),
        400,
        "ya está reservada"
      )
    );

    cy.then(() =>
      cy.request(
        asClient(clienteToken, {
          method: "POST",
          url: `${apiUrl}/api/orders/${pedidoPagado}/pay`,
          body: { metodoPago: "TARJETA", simularResultado: "APROBADO" }
        })
      )
    ).then((response) => {
      expect(response.body.estado).to.eq("PAGADO");
      expect(response.body.referenciaPago).to.match(/^SANDBOX-/);
      expect(response.body.items[0].estadoReserva).to.eq("VENDIDA");
    });

    cy.then(() => estadoPrenda(garmentA)).its("estadoComercial").should("eq", "VENDIDA");

    cy.then(() => cy.request(`${apiUrl}/api/sales/garment-unit/${garmentA}`)).then((response) => {
      expect(response.body).to.have.length(1);
      expect(response.body[0].canalVenta).to.eq("ONLINE");
      expect(response.body[0].total).to.eq(PRECIO);
    });

    // Pagar dos veces no se puede
    cy.then(() =>
      expectError(
        asClient(clienteToken, {
          method: "POST",
          url: `${apiUrl}/api/orders/${pedidoPagado}/pay`,
          body: { metodoPago: "TARJETA", simularResultado: "APROBADO" }
        }),
        400,
        "estado: PAGADO"
      )
    );
  });

  it("Pago rechazado y cancelación: la prenda vuelve a estar disponible", () => {
    let pedido;

    cy.request(asClient(clienteToken, { method: "POST", url: `${apiUrl}/api/orders`, body: datosEnvio([garmentB]) }))
      .then((response) => {
        pedido = response.body.id;
        return cy.request(
          asClient(clienteToken, {
            method: "POST",
            url: `${apiUrl}/api/orders/${pedido}/pay`,
            body: { metodoPago: "PSE", simularResultado: "RECHAZADO" }
          })
        );
      })
      .then((response) => {
        expect(response.body.estado).to.eq("CANCELADO");
        expect(response.body.motivoCancelacion).to.contain("Pago rechazado");
        expect(response.body.items[0].estadoReserva).to.eq("LIBERADA");
      });

    cy.then(() => estadoPrenda(garmentB)).its("estadoComercial").should("eq", "DISPONIBLE");

    cy.then(() =>
      cy.request(asClient(clienteToken, { method: "POST", url: `${apiUrl}/api/orders`, body: datosEnvio([garmentB]) }))
    )
      .then((response) => {
        pedido = response.body.id;
        return cy.request(
          asClient(clienteToken, {
            method: "POST",
            url: `${apiUrl}/api/orders/${pedido}/cancel`,
            body: { motivo: "Cambié de opinión" }
          })
        );
      })
      .then((response) => {
        expect(response.body.estado).to.eq("CANCELADO");
        expect(response.body.motivoCancelacion).to.eq("Cancelado por el cliente: Cambié de opinión");
      });

    cy.then(() => estadoPrenda(garmentB)).its("estadoComercial").should("eq", "DISPONIBLE");
  });

  it("El personal gestiona el envío y la prenda termina entregada al cliente", () => {
    cy.request("PATCH", `${apiUrl}/api/orders/${pedidoPagado}/status`, { estado: "ENVIADO", numeroGuia: `GUIA-${timestamp}` })
      .then((response) => {
        expect(response.body.estado).to.eq("ENVIADO");
        expect(response.body.numeroGuia).to.eq(`GUIA-${timestamp}`);
        return cy.request("PATCH", `${apiUrl}/api/orders/${pedidoPagado}/status`, { estado: "ENTREGADO" });
      })
      .then((response) => {
        expect(response.body.estado).to.eq("ENTREGADO");
        expect(response.body.fechaEntrega).to.exist;
      });

    cy.then(() => estadoPrenda(garmentA)).then((garment) => {
      expect(garment.estadoComercial).to.eq("ENTREGADA");
      expect(garment.ubicacionActual).to.eq("CLIENTE");
    });

    cy.then(() => cy.request(asClient(clienteToken, { url: `${apiUrl}/api/orders/my` }))).then((response) => {
      expect(response.body.map((pedido) => pedido.estado)).to.include("ENTREGADO");
    });
  });

  it("Permisos: cada cliente ve solo sus pedidos y el personal no compra", () => {
    expectError({ method: "POST", url: `${apiUrl}/api/orders`, anonymous: true, body: datosEnvio([garmentB]) }, 401);
    expectError({ method: "POST", url: `${apiUrl}/api/orders`, body: datosEnvio([garmentB]) }, 403);
    expectError(asClient(clienteToken, { url: `${apiUrl}/api/orders` }), 403);
    expectError(asClient(otroClienteToken, { url: `${apiUrl}/api/orders/${pedidoPagado}` }), 404, "Pedido no encontrado");
    expectError(
      asClient(clienteToken, { method: "PATCH", url: `${apiUrl}/api/orders/${pedidoPagado}/status`, body: { estado: "ENTREGADO" } }),
      403
    );
    expectError({ method: "POST", url: `${apiUrl}/api/garment-units/${garmentB}/reserve` }, 403);

    cy.request(`${apiUrl}/api/orders?estado=ENTREGADO`).then((response) => {
      expect(response.body.map((pedido) => pedido.id)).to.include(pedidoPagado);
    });
  });

  it("Los escaneos de códigos inventados quedan en el historial", () => {
    const tokenFalso = `FALSO-${timestamp}`;

    expectError({ url: `${apiUrl}/api/public/qr/${tokenFalso}/authenticity`, anonymous: true }, 404);

    cy.request(`${apiUrl}/api/qr-scans?resultado=NO_ENCONTRADO`).then((response) => {
      expect(response.body.map((scan) => scan.tokenConsultado)).to.include(tokenFalso);
    });

    expectError(asClient(clienteToken, { url: `${apiUrl}/api/qr-scans` }), 403);
  });
});
