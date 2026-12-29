/**
 * Parte 5 · API del panel: imágenes en el servidor, ciclo del diseño, producto desde un diseño
 * aprobado, lote completo hasta la venta (con rechazo y reproceso), usuarios y permisos por rol.
 * Necesita el backend.
 */
describe("Parte 5 - API del panel de administración", () => {
  const apiUrl = Cypress.expose("apiUrl");
  const ts = Date.now();
  const PNG = "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg==";
  const TODO_BIEN = { tallaCorrecta: true, colorCorrecto: true, disenoCorrecto: true, estampadoCorrecto: true, acabadoCorrecto: true, qrFunciona: true };

  let collectionId;
  let designId;
  let productId;
  let loteId;
  let unidades = [];
  let imagenUrl;

  const como = (token, request) => ({ ...request, headers: { ...(request.headers || {}), Authorization: `Bearer ${token}` } });
  const esperarError = (request, status) =>
    cy.request({ ...request, failOnStatusCode: false }).its("status").should("eq", status);

  /** Sube un archivo con FormData en el campo "archivo". */
  const subir = (bytes, tipo, nombre, token) => {
    const form = new FormData();
    form.append("archivo", new Blob([bytes], { type: tipo }), nombre);
    const headers = token === null ? {} : { Authorization: `Bearer ${token || Cypress.expose("adminToken")}` };
    return cy.wrap(fetch(`${apiUrl}/api/files`, { method: "POST", headers, body: form }).then(async (r) => ({ status: r.status, body: await r.json().catch(() => null) })));
  };
  const pngBytes = () => Uint8Array.from(atob(PNG), (c) => c.charCodeAt(0));

  before(() => {
    cy.request("POST", `${apiUrl}/api/collections`, { nombre: `Colección P5 ${ts}`, descripcion: "Pruebas Parte 5", fechaLanzamiento: "2027-01-01T00:00:00", limiteUnidades: 20 })
      .then((r) => { collectionId = r.body.id; });
  });

  after(() => {
    // el producto de prueba no debe quedar visible en la tienda
    if (productId) cy.request({ method: "PATCH", url: `${apiUrl}/api/products/${productId}`, body: { estado: "INACTIVO" }, failOnStatusCode: false });
  });

  it("guarda imágenes en el servidor y rechaza lo que no es imagen", () => {
    subir(pngBytes(), "image/png", "a.png", null).its("status").should("eq", 401);
    subir(pngBytes(), "image/png", "a.png").then((r) => {
      expect(r.status).to.eq(200);
      expect(r.body.url).to.match(/^\/api\/files\/[a-f0-9]{32}\.png$/);
      imagenUrl = r.body.url;
      cy.request({ url: `${apiUrl}${imagenUrl}`, anonymous: true }).then((img) => {
        expect(img.headers["content-type"]).to.contain("image/png");
        expect(img.headers["x-content-type-options"]).to.eq("nosniff");
      });
    });
    subir(new TextEncoder().encode("<svg xmlns='http://www.w3.org/2000/svg'><script>alert(1)</script></svg>"), "image/svg+xml", "x.svg")
      .its("status").should("eq", 400);
    cy.request({ url: `${apiUrl}/api/files/no-existe.png`, anonymous: true, failOnStatusCode: false }).its("status").should("be.oneOf", [400, 404]);
  });

  it("los diseños son privados y siguen borrador, revisión y aprobado", () => {
    esperarError({ url: `${apiUrl}/api/designs`, anonymous: true }, 401);
    cy.request("POST", `${apiUrl}/api/designs`, {
      nombre: `Diseño P5 ${ts}`, imagenUrl, colorPrincipal: "#111111", collectionId, prenda: "oversize", estado: "BORRADOR", datos: JSON.stringify({ capas: [] })
    }).then((r) => {
      designId = r.body.id;
      expect(r.body.estado).to.eq("BORRADOR");
      expect(r.body.productos).to.eq(0);
    });
    cy.then(() => esperarError({ method: "PATCH", url: `${apiUrl}/api/designs/${designId}/estado`, body: { estado: "APROBADO" } }, 400));
    cy.then(() => cy.request("PATCH", `${apiUrl}/api/designs/${designId}/estado`, { estado: "EN_REVISION" })).its("body.estado").should("eq", "EN_REVISION");
    cy.then(() => cy.request("PATCH", `${apiUrl}/api/designs/${designId}/estado`, { estado: "APROBADO" })).its("body.estado").should("eq", "APROBADO");
  });

  it("crea un producto desde el diseño aprobado y protege el diseño", () => {
    cy.request("POST", `${apiUrl}/api/products`, {
      nombre: `Producto P5 ${ts}`, descripcion: "Parte 5", categoria: "Camisetas", precio: 99000, collectionId, designId,
      limiteUnidades: 10, slug: `p5-${ts}`, media: JSON.stringify({ fotos: [imagenUrl] }), sello: "Nuevo", selloTipo: "oro"
    }).then((r) => { productId = r.body.id; });
    cy.then(() => esperarError({ method: "DELETE", url: `${apiUrl}/api/designs/${designId}` }, 400));
    cy.then(() => esperarError({ method: "PATCH", url: `${apiUrl}/api/designs/${designId}/estado`, body: { estado: "ARCHIVADO" } }, 400));
  });

  it("lleva un lote de confección a la venta, con rechazo y reproceso", () => {
    cy.request("POST", `${apiUrl}/api/production-batches`, {
      productId, collectionId, designId, responsable: "Cypress", items: [{ talla: "M", color: "Negro", cantidad: 2 }]
    }).then((r) => { loteId = r.body.id; });
    cy.then(() => cy.request(`${apiUrl}/api/production-batches/${loteId}`)).its("body.items").should("have.length", 1);
    cy.then(() => cy.request(`${apiUrl}/api/garment-units/production-batch/${loteId}`)).then((r) => {
      unidades = r.body;
      expect(unidades).to.have.length(2);
    });
    cy.then(() => unidades.forEach((u) => {
      cy.request("POST", `${apiUrl}/api/production-steps`, { garmentUnitId: u.id, nombrePaso: "CONFECCION_Y_ESTAMPADO" })
        .then((p) => cy.request("PATCH", `${apiUrl}/api/production-steps/${p.body.id}/complete`, { observacion: "Listo" }))
        .then(() => cy.request("POST", `${apiUrl}/api/production-steps/garment-unit/${u.id}/finish`))
        .its("body.estadoProduccion").should("eq", "EN_CALIDAD");
    }));
    cy.then(() => cy.request("POST", `${apiUrl}/api/quality-reviews`, { garmentUnitId: unidades[0].id, ...TODO_BIEN }));
    cy.then(() => cy.request("POST", `${apiUrl}/api/quality-reviews`, { garmentUnitId: unidades[1].id, ...TODO_BIEN, estampadoCorrecto: false, observacion: "Estampado corrido" }));
    cy.then(() => cy.request(`${apiUrl}/api/garment-units/${unidades[1].id}`)).its("body.estadoProduccion").should("eq", "RECHAZADA");
    cy.then(() => cy.request("POST", `${apiUrl}/api/production-steps`, { garmentUnitId: unidades[1].id, nombrePaso: "REPROCESO_1" })
      .then((p) => cy.request("PATCH", `${apiUrl}/api/production-steps/${p.body.id}/complete`, { observacion: "Listo" }))
      .then(() => cy.request("POST", `${apiUrl}/api/production-steps/garment-unit/${unidades[1].id}/finish`))
      .its("body.estadoProduccion").should("eq", "EN_CALIDAD"));
    cy.then(() => cy.request("POST", `${apiUrl}/api/quality-reviews`, { garmentUnitId: unidades[1].id, ...TODO_BIEN }));
    cy.then(() => unidades.forEach((u) => {
      cy.request("POST", `${apiUrl}/api/qr-tokens`, { garmentUnitId: u.id })
        .then(() => cy.request(`${apiUrl}/api/garment-units/${u.id}`))
        .then((g) => cy.request("POST", `${apiUrl}/api/inventory-movements`, {
          garmentUnitId: u.id, tipoMovimiento: "TRASLADO", ubicacionOrigen: g.body.ubicacionActual, ubicacionDestino: "VENTA_ONLINE", estadoInventario: "DISPONIBLE", observacion: "Cypress P5"
        }));
    }));
    cy.then(() => cy.request({ url: `${apiUrl}/api/public/stock/product/${productId}`, anonymous: true }))
      .its("body").then((stock) => expect(JSON.stringify(stock)).to.contain('"M"'));
    cy.then(() => cy.request(`${apiUrl}/api/inventory-movements/garment-unit/${unidades[0].id}`)).its("body").should("have.length.at.least", 1);
  });

  it("crea empleados y cada rol ve solo lo suyo", () => {
    const correo = `p5.${ts}@origincrow.test`;
    const clave = `Prueba-${ts}`;
    let empleadoId;
    let token;
    cy.request("POST", `${apiUrl}/api/auth/users`, { nombre: "Producción P5", correo, password: clave, rol: "PRODUCCION" })
      .then((r) => { expect(r.status).to.eq(201); empleadoId = r.body.id; });
    cy.then(() => cy.request({ method: "POST", url: `${apiUrl}/api/auth/login`, anonymous: true, body: { correo, password: clave } }))
      .then((r) => { token = r.body.token; });
    cy.then(() => cy.request(como(token, { url: `${apiUrl}/api/designs` }))).its("status").should("eq", 200);
    cy.then(() => esperarError(como(token, { url: `${apiUrl}/api/auth/users` }), 403));
    cy.then(() => esperarError(como(token, { url: `${apiUrl}/api/reports/summary` }), 403));
    cy.then(() => esperarError(como(token, { method: "PATCH", url: `${apiUrl}/api/products/${productId}`, body: { precio: 1 } }), 403));
    cy.then(() => cy.request("PATCH", `${apiUrl}/api/auth/users/${empleadoId}/status`, { estado: "INACTIVO" })).its("body.estado").should("eq", "INACTIVO");
    cy.then(() => cy.request({ method: "POST", url: `${apiUrl}/api/auth/login`, anonymous: true, failOnStatusCode: false, body: { correo, password: clave } }))
      .its("status").should("be.oneOf", [401, 403]);
  });

  it("los reportes responden para el administrador", () => {
    ["summary", "sales-by-channel", "garments-by-production-status", "customers-general"].forEach((r) => {
      cy.request(`${apiUrl}/api/reports/${r}`).its("status").should("eq", 200);
    });
  });
});
