/**
 * Parte 4 · API de la tienda: datos de tienda del producto, stock público, cupón y envío,
 * y "mis prendas" (vincular una prenda comprada y ver los escaneos). Necesita el backend.
 */
describe("Parte 4 - API de la tienda online", () => {
  const apiUrl = Cypress.expose("apiUrl");
  const ts = Date.now();
  const SLUG = `prueba-${ts}`;
  const PRECIO = 120000;

  let collectionId;
  let designId;
  let productId;
  const prendas = [];
  const tokens = {};
  let cliente;
  let otroCliente;
  let pedidoId;

  const como = (token, request) => ({ ...request, headers: { ...(request.headers || {}), Authorization: `Bearer ${token}` } });
  const anonimo = (request) => ({ ...request, anonymous: true });
  const esperarError = (request, status, texto) =>
    cy.request({ ...request, failOnStatusCode: false }).then((r) => {
      expect(r.status).to.eq(status);
      if (texto) expect(JSON.stringify(r.body)).to.contain(texto);
    });

  /** Prenda numerada por el flujo real hasta DISPONIBLE en VENTA_ONLINE, con su QR. */
  const prendaDisponible = (numeroEdicion) => {
    let id;
    return cy.request("POST", `${apiUrl}/api/garment-units`, {
      productId, collectionId, designId, numeroEdicion, talla: "M", color: "Negro", ubicacionActual: "BODEGA"
    })
      .then((r) => { id = r.body.id; return cy.request("POST", `${apiUrl}/api/production-steps`, { garmentUnitId: id, nombrePaso: `P4_${ts}_${numeroEdicion}`, responsableId: 1 }); })
      .then((r) => cy.request("PATCH", `${apiUrl}/api/production-steps/${r.body.id}/complete`, { observacion: "ok", responsableId: 1 }))
      .then(() => cy.request("POST", `${apiUrl}/api/production-steps/garment-unit/${id}/finish`))
      .then(() => cy.request("POST", `${apiUrl}/api/quality-reviews`, {
        garmentUnitId: id, tallaCorrecta: true, colorCorrecto: true, disenoCorrecto: true, estampadoCorrecto: true, acabadoCorrecto: true, qrFunciona: true
      }))
      .then(() => cy.request("POST", `${apiUrl}/api/qr-tokens`, { garmentUnitId: id }))
      .then((r) => { tokens[id] = r.body.token; })
      .then(() => cy.request("POST", `${apiUrl}/api/inventory-movements`, {
        garmentUnitId: id, tipoMovimiento: "TRASLADO", ubicacionOrigen: "BODEGA", ubicacionDestino: "VENTA_ONLINE", estadoInventario: "DISPONIBLE"
      }))
      .then(() => { prendas.push(id); });
  };

  const registrar = (nombre, correo) =>
    cy.registrarCliente({ nombre, correo, password: "ClaveTienda2026" }).then((sesion) => sesion.token);

  before(() => {
    cy.request("POST", `${apiUrl}/api/collections`, { nombre: `Colección P4 ${ts}`, descripcion: "Pruebas Parte 4", fechaLanzamiento: "2027-01-01T00:00:00", limiteUnidades: 20 })
      .then((r) => { collectionId = r.body.id; return cy.request("POST", `${apiUrl}/api/designs`, { nombre: `Diseño P4 ${ts}`, imagenUrl: "/img/n/duelo-frente.webp", colorPrincipal: "Negro", collectionId }); })
      .then((r) => {
        designId = r.body.id;
        return cy.request("POST", `${apiUrl}/api/products`, {
          nombre: `Camiseta P4 ${ts}`, descripcion: "Producto de prueba", categoria: "Camisetas", precio: PRECIO, limiteUnidades: 10,
          collectionId, designId, slug: SLUG, precioAnterior: 150000, sello: "-20%", selloTipo: "rojo",
          media: JSON.stringify({ fotos: ["n/duelo-frente", "n/duelo-espalda"] }), destacado: true, orden: 1
        });
      })
      .then((r) => { productId = r.body.id; })
      .then(() => prendaDisponible(1))
      .then(() => prendaDisponible(2))
      .then(() => registrar("Cliente P4", `p4.${ts}@origincrow.test`)).then((t) => { cliente = t; })
      .then(() => registrar("Otro P4", `p4otro.${ts}@origincrow.test`)).then((t) => { otroCliente = t; });
  });

  // El producto de prueba tiene slug: se desactiva al final para que no salga en la tienda
  after(() => {
    if (productId) cy.request("PATCH", `${apiUrl}/api/products/${productId}`, { estado: "INACTIVO" });
  });

  it("El producto guarda los datos de la tienda y se busca por slug sin sesión", () => {
    cy.request(anonimo({ url: `${apiUrl}/api/products/slug/${SLUG}` })).then((r) => {
      expect(r.body.id).to.eq(productId);
      expect(r.body.precioAnterior).to.eq(150000);
      expect(r.body.sello).to.eq("-20%");
      expect(r.body.destacado).to.eq(true);
      expect(JSON.parse(r.body.media).fotos).to.have.length(2);
    });
    esperarError({ method: "POST", url: `${apiUrl}/api/products`, body: { nombre: "Otra", precio: 1000, limiteUnidades: 1, collectionId, designId, slug: SLUG } }, 400, "slug");
    esperarError({ method: "PATCH", url: `${apiUrl}/api/products/${productId}`, body: { precioAnterior: 100000 } }, 400, "precio anterior");
    esperarError(anonimo({ method: "PATCH", url: `${apiUrl}/api/products/${productId}`, body: { precio: 1 } }), 401);
    cy.request("PATCH", `${apiUrl}/api/products/${productId}`, { quitarDescuento: true, sello: "" }).then((r) => {
      expect(r.body.precioAnterior).to.eq(null);
      expect(r.body.sello).to.eq(null);
    });
  });

  it("El stock público muestra cuántas quedan por talla sin dar datos internos", () => {
    cy.request(anonimo({ url: `${apiUrl}/api/public/stock/product/${productId}` })).then((r) => {
      expect(r.body.disponibles).to.eq(2);
      expect(r.body.tallas[0].talla).to.eq("M");
      expect(r.body.tallas[0].unidades.map((u) => u.id)).to.have.members(prendas);
      expect(JSON.stringify(r.body)).not.to.contain("ubicacion");
      expect(JSON.stringify(r.body)).not.to.contain("productionBatch");
    });
    esperarError(anonimo({ method: "POST", url: `${apiUrl}/api/public/stock`, body: {} }), 403);
  });

  it("El registro rechaza contraseñas de menos de 8 caracteres", () => {
    esperarError(anonimo({ method: "POST", url: `${apiUrl}/api/auth/register`, body: { nombre: "Corta", correo: `corta.${ts}@origincrow.test`, password: "1234567" } }), 400, "8");
  });

  it("El pedido aplica el cupón CROW10 y cobra el envío por debajo de $250.000", () => {
    const envio = { nombreDestinatario: "Cliente P4", telefono: "3001234567", direccionEnvio: "Calle 10 # 20-30", ciudad: "Medellín" };
    esperarError(como(cliente, { method: "POST", url: `${apiUrl}/api/orders`, body: { ...envio, garmentUnitIds: [prendas[0]], cupon: "NOEXISTE" } }), 400, "NOEXISTE");
    cy.request(anonimo({ url: `${apiUrl}/api/public/stock/product/${productId}` })).its("body.disponibles").should("eq", 2);

    cy.request(como(cliente, { method: "POST", url: `${apiUrl}/api/orders`, body: { ...envio, garmentUnitIds: [prendas[0]], cupon: "crow10" } })).then((r) => {
      expect(r.body.subtotal).to.eq(PRECIO);
      expect(r.body.descuento).to.eq(PRECIO * 0.1);
      expect(r.body.envio).to.eq(12000);
      expect(r.body.total).to.eq(PRECIO * 0.9 + 12000);
      expect(r.body.cupon).to.eq("CROW10");
      expect(r.body.segundosParaPagar).to.be.within(1700, 1800);
      pedidoId = r.body.id;
    });
    cy.request(anonimo({ url: `${apiUrl}/api/public/stock/product/${productId}` })).its("body.disponibles").should("eq", 1);
  });

  it("Mis prendas: solo se vincula una prenda comprada y a un solo dueño", () => {
    const vincular = (token, codigo) => ({ method: "POST", url: `${apiUrl}/api/my-garments`, body: { token: codigo }, headers: { Authorization: `Bearer ${token}` } });

    // antes de pagar no se puede vincular
    cy.then(() => esperarError(vincular(cliente, tokens[prendas[0]]), 400, "todavía no se ha vendido"));
    cy.then(() => cy.request(como(cliente, { method: "POST", url: `${apiUrl}/api/orders/${pedidoId}/pay`, body: { metodoPago: "NEQUI", simularResultado: "APROBADO" } })))
      .its("body.estado").should("eq", "PAGADO");

    cy.then(() => cy.request(vincular(cliente, tokens[prendas[0]]))).then((r) => {
      expect(r.body.garmentUnitId).to.eq(prendas[0]);
      expect(r.body.productoSlug).to.eq(SLUG);
    });
    cy.then(() => esperarError(vincular(otroCliente, tokens[prendas[0]]), 400, "otra cuenta"));
    cy.then(() => esperarError(vincular(cliente, "OC-NO-EXISTE"), 404));

    cy.request(como(cliente, { url: `${apiUrl}/api/my-garments` })).its("body").should((lista) => {
      expect(lista.map((g) => g.garmentUnitId)).to.include(prendas[0]);
    });
    cy.then(() => cy.request(anonimo({ url: `${apiUrl}/api/public/qr/${tokens[prendas[0]]}/owner` })))
      .its("body.registrada").should("eq", true);

    // el escaneo con sesión queda en el historial del cliente
    cy.then(() => cy.request(como(cliente, { url: `${apiUrl}/api/my-garments/verify/${tokens[prendas[0]]}` }))).then((r) => {
      expect(r.body.esMia).to.eq(true);
      expect(r.body.prenda.autenticidad).to.eq("AUTENTICA");
    });
    cy.request(como(cliente, { url: `${apiUrl}/api/my-garments/scans` })).its("body").should((lista) => {
      expect(lista[0].token).to.eq(tokens[prendas[0]]);
      expect(lista[0].esMia).to.eq(true);
    });

    // el personal y los anónimos no entran a "mis prendas"
    esperarError(anonimo({ url: `${apiUrl}/api/my-garments` }), 401);
    esperarError({ url: `${apiUrl}/api/my-garments` }, 403);
  });
});
