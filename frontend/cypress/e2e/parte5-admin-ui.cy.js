/**
 * Parte 5 · Panel de administración (interfaz). El API se simula con cy.intercept,
 * así que solo necesita el frontend corriendo (npm run dev).
 */
describe("Parte 5 - Panel de administración (interfaz)", () => {
  const conSesion = (rol, nombre = "Ana Prueba") => ({
    onBeforeLoad(win) {
      win.localStorage.setItem("oc-sesion", JSON.stringify({
        token: "token-de-prueba",
        usuario: { id: 3, nombre, correo: "ana@origincrow.test", rol }
      }));
    }
  });

  const unidad = (id, n, estadoProduccion, extra = {}) => ({
    id, productId: 1, collectionId: 1, productionBatchId: 9, designId: 1, numeroEdicion: n, talla: "M", color: "Negro",
    estadoProduccion, estadoComercial: "NO_DISPONIBLE", ubicacionActual: "PRODUCCION", ...extra
  });

  beforeEach(() => {
    cy.intercept("GET", "/api/auth/me", { statusCode: 200, body: { correo: "ana@origincrow.test", rol: "ADMINISTRADOR" } });
    cy.intercept("GET", "/api/orders*", []);
    cy.intercept("GET", "/api/designs", []);
    cy.intercept("GET", "/api/garment-units/estado-produccion/*", []);
    cy.intercept("GET", "/api/products", [{ id: 1, nombre: "Camiseta Prueba", categoria: "Camisetas", precio: 99000, estado: "ACTIVO", collectionId: 1, collectionNombre: "Origen", designId: 1, slug: "camiseta-prueba", media: null }]);
    cy.intercept("GET", "/api/public/stock", []);
    cy.intercept("GET", "/api/collections", [{ id: 1, nombre: "Origen", estado: "ACTIVA" }]);
  });

  it("Un cliente no entra al panel", () => {
    cy.intercept("POST", "/api/auth/login", { token: "t", userId: 8, nombre: "Cliente", correo: "c@prueba.co", rol: "CLIENTE" });
    cy.intercept("POST", "/api/auth/logout", { statusCode: 204 });
    cy.visit("/admin");
    cy.location("pathname").should("eq", "/admin/entrar");
    cy.get("#correo").type("c@prueba.co");
    cy.get("#password").type("una-clave-de-prueba", { log: false });
    cy.get("form button.b.azul").click();
    cy.location("pathname").should("eq", "/admin/entrar");
    cy.get(".msj").should("be.visible");
  });

  it("El menú cambia según el rol", () => {
    cy.visit("/admin", conSesion("CALIDAD"));
    cy.get(".adm-nav").should("contain", "Producción y calidad").and("not.contain", "Usuarios").and("not.contain", "Reportes").and("not.contain", "Pedidos");
    cy.visit("/admin/usuarios", conSesion("CALIDAD"));
    cy.get("main").should("contain", "Sin permiso");
  });

  it("El administrador ve sus pendientes con enlaces", () => {
    cy.intercept("GET", "/api/orders?estado=PAGADO", [{ id: 1 }, { id: 2 }]);
    cy.visit("/admin", conSesion("ADMINISTRADOR"));
    cy.contains("h1", "Hola, Ana");
    cy.contains("a", "pedidos pagados por enviar").should("have.attr", "href", "/admin/pedidos?estado=PAGADO");
  });

  it("Un lote muestra en qué etapa va cada prenda y el siguiente paso", () => {
    cy.intercept("GET", "/api/production-batches", [{ id: 9, productId: 1, collectionId: 1, designId: 1, cantidadTotal: 3, responsable: "Ana", fechaCreacion: "2026-12-20T10:00:00", items: [{ talla: "M", cantidad: 3 }] }]);
    cy.intercept("GET", "/api/garment-units/production-batch/9", [unidad(1, 1, "EN_CALIDAD"), unidad(2, 2, "EN_CALIDAD"), unidad(3, 3, "APROBADA")]);
    cy.intercept("GET", "/api/production-steps", [1, 2, 3].map((g) => ({ id: g, garmentUnitId: g, nombrePaso: "CONFECCION_Y_ESTAMPADO", estado: "COMPLETADO" })));
    cy.intercept("GET", "/api/qr-tokens", []);
    let revisadas = 0;
    cy.intercept("POST", "/api/quality-reviews", (req) => { revisadas++; expect(req.body.qrFunciona).to.eq(true); req.reply({ id: revisadas }); }).as("calidad");
    cy.visit("/admin/produccion", conSesion("CALIDAD"));
    cy.get("article.lote").should("contain", "Lote #9").and("contain", "3 prendas");
    cy.contains("button", "Nuevo lote").should("not.exist");
    cy.contains("button", "Generar QR").should("not.exist");
    cy.contains("button", "Aprobar calidad (2)").click();
    cy.wait(["@calidad", "@calidad"]).then(() => expect(revisadas).to.eq(2));
  });

  it("Rechazar una prenda exige marcar qué falló y escribir el motivo", () => {
    cy.intercept("GET", "/api/production-batches", [{ id: 9, productId: 1, collectionId: 1, designId: 1, cantidadTotal: 1, items: [{ talla: "M", cantidad: 1 }] }]);
    cy.intercept("GET", "/api/garment-units/production-batch/9", [unidad(1, 1, "EN_CALIDAD")]);
    cy.intercept("GET", "/api/production-steps", []);
    cy.intercept("GET", "/api/qr-tokens", []);
    cy.intercept("POST", "/api/quality-reviews", (req) => {
      expect(req.body.estampadoCorrecto).to.eq(false);
      expect(req.body.observacion).to.eq("Estampado corrido");
      req.reply({ id: 1 });
    }).as("rechazo");
    cy.visit("/admin/produccion", conSesion("CALIDAD"));
    cy.contains("button", "Ver prendas").click();
    cy.contains("button", "Rechazar").click();
    cy.get(".dialogo").contains("button", "Rechazar").click();
    cy.get(".dialogo").should("contain", "Marca al menos un punto");
    cy.get(".dialogo").contains("label", "Estampado").find("input").uncheck();
    cy.get(".dialogo textarea").type("Estampado corrido");
    cy.get(".dialogo").contains("button", "Rechazar").click();
    cy.wait("@rechazo");
  });

  it("Despachar un pedido pide el número de guía", () => {
    const pedido = { id: 5, estado: "PAGADO", nombreDestinatario: "Valeria", telefono: "3001234567", direccionEnvio: "Cra 1", ciudad: "Medellín", total: 120000, subtotal: 120000, envio: 0, items: [{ id: 1, nombreProducto: "Camiseta", talla: "M", numeroEdicion: 4, precioUnitario: 120000 }], fechaCreacion: "2026-12-20T10:00:00" };
    cy.intercept("GET", "/api/orders", [pedido]);
    cy.intercept("PATCH", "/api/orders/5/status", (req) => {
      expect(req.body).to.deep.eq({ estado: "ENVIADO", numeroGuia: "700123456" });
      req.reply({ ...pedido, estado: "ENVIADO", numeroGuia: "700123456" });
    }).as("enviar");
    cy.visit("/admin/pedidos", conSesion("ADMINISTRADOR"));
    cy.get(".tabla tbody tr").first().click();
    cy.contains("button", "Marcar como enviado").click();
    cy.get(".lateral").should("contain", "número de guía");
    cy.get(".lateral input").first().type("700123456");
    cy.contains("button", "Marcar como enviado").click();
    cy.wait("@enviar");
    cy.get(".lateral").should("contain", "Marcar como entregado");
  });

  it("Crear un empleado valida la contraseña", () => {
    cy.intercept("GET", "/api/auth/users", [{ id: 3, nombre: "Ana Prueba", correo: "ana@origincrow.test", rol: "ADMINISTRADOR", estado: "ACTIVO" }]);
    cy.intercept("POST", "/api/auth/users", (req) => req.reply(201, { id: 9, ...req.body, password: undefined, estado: "ACTIVO" })).as("crear");
    cy.visit("/admin/usuarios", conSesion("ADMINISTRADOR"));
    cy.get(".tabla").should("contain", "(tú)");
    cy.contains("button", "Nuevo empleado").click();
    cy.get(".lateral input").eq(0).type("Luis Taller");
    cy.get(".lateral input").eq(1).type("luis@origincrow.test");
    cy.get(".lateral input").eq(2).type("corta", { log: false });
    cy.contains("button", "Crear cuenta").click();
    cy.get(".lateral").should("contain", "al menos 8");
    cy.get(".lateral input").eq(2).clear().type("una-clave-larga", { log: false });
    cy.contains("button", "Crear cuenta").click();
    cy.wait("@crear").its("request.body.rol").should("eq", "PRODUCCION");
    cy.get(".tabla").should("contain", "Luis Taller");
  });
});
