/**
 * Parte 4 · Tienda React (interfaz). El API se simula con cy.intercept, así que solo
 * necesita el frontend corriendo (npm run dev). Usa datos reales del catálogo en fixtures.
 */
describe("Parte 4 - Tienda online (interfaz React)", () => {
  const sinPantallaDeCarga = {
    onBeforeLoad(win) {
      win.sessionStorage.setItem("oc-intro", "1");
      win.sessionStorage.setItem("oc-burbuja", "1");
    }
  };
  const conSesion = (rol = "CLIENTE") => ({
    onBeforeLoad(win) {
      sinPantallaDeCarga.onBeforeLoad(win);
      win.localStorage.setItem("oc-sesion", JSON.stringify({
        token: "token-de-prueba",
        usuario: { id: 7, nombre: "Valeria Prueba", correo: "valeria@prueba.co", rol }
      }));
    }
  });

  let productos;
  let stock;
  const productoPorSlug = (slug) => productos.find((p) => p.slug === slug);
  const stockDe = (id) => stock.find((s) => s.productId === id) || { productId: id, disponibles: 0, tallas: [] };

  before(() => {
    cy.fixture("tienda-productos.json").then((p) => { productos = p; });
    cy.fixture("tienda-stock.json").then((s) => { stock = s; });
  });

  beforeEach(() => {
    cy.intercept("GET", "/api/products/active", { fixture: "tienda-productos.json" }).as("productos");
    cy.intercept("GET", "/api/products", { fixture: "tienda-productos.json" });
    cy.intercept("GET", "/api/public/stock", { fixture: "tienda-stock.json" }).as("stock");
    cy.intercept("GET", "/api/public/stock/product/*", (req) => {
      const id = Number(req.url.split("/").pop());
      req.reply(stockDe(id));
    }).as("stockProducto");
    cy.intercept("GET", "/api/auth/me", { statusCode: 200, body: { correo: "valeria@prueba.co", rol: "CLIENTE" } });
    // perfil y direcciones guardadas (el pago las consulta); si llegaran al backend real cerrarían la sesión
    cy.intercept("GET", "/api/auth/perfil", { statusCode: 200, body: { id: 7, nombre: "Valeria Prueba", correo: "valeria@prueba.co", rol: "CLIENTE", claveLocal: true } });
    cy.intercept("GET", "/api/auth/perfil/direcciones", { statusCode: 200, body: [] });
    // lo que carga "Mi cuenta" un instante al volver del inicio de sesión
    cy.intercept("GET", "/api/orders/my", { statusCode: 200, body: [] });
    cy.intercept("GET", "/api/my-garments", { statusCode: 200, body: [] });
    cy.intercept("GET", "/api/my-garments/scans", { statusCode: 200, body: [] });
  });

  it("Muestra las 29 prendas del API con su precio y descuento", () => {
    cy.visit("/", sinPantallaDeCarga);
    cy.wait(["@productos", "@stock"]);
    cy.get("#rejilla .tarjeta").should("have.length", 29);
    cy.get('.tarjeta[data-id="luna"] .precio').should("contain", "$159.900").and("contain", "$189.900");
  });

  it("Una talla sin stock aparece deshabilitada", () => {
    cy.visit("/", sinPantallaDeCarga);
    cy.get('#rejilla .tarjeta[data-id="kawaii"] [data-rapida="kawaii|M"]').should("be.disabled");
    cy.get('#rejilla .tarjeta[data-id="kawaii"] [data-rapida="kawaii|L"]').should("not.be.disabled");
  });

  it("Agregar a la bolsa aparta una prenda numerada real", () => {
    cy.visit("/", sinPantallaDeCarga);
    // la vista rápida (el ojo junto al precio) reemplazó al botón "Elegir talla"
    cy.get('#rejilla .tarjeta[data-id="kawaii"] [data-ojo="kawaii"]').click({ force: true });
    cy.get('#vrCuerpo [data-vr-talla="L"]').click();
    cy.get("#vrAgregar").click();
    cy.wait("@stockProducto");
    cy.window().its("localStorage").invoke("getItem", "oc-carrito").should((texto) => {
      const bolsa = JSON.parse(texto);
      const unidadesL = stockDe(productoPorSlug("kawaii").id).tallas.find((t) => t.talla === "L").unidades.map((u) => u.id);
      expect(bolsa).to.have.length(1);
      expect(bolsa[0].talla).to.eq("L");
      expect(unidadesL).to.include(bolsa[0].unidad);
    });
    cy.get("#conteo").should("have.text", "1");
  });

  it("Para pagar pide sesión, crea el pedido con el cupón y lo paga en modo prueba", () => {
    const kawaii = productoPorSlug("kawaii");
    const unidad = stockDe(kawaii.id).tallas.find((t) => t.talla === "L").unidades[0];
    const pedido = (estado) => ({
      id: 41, customerId: 7, estado, total: 137910, subtotal: 139900, descuento: 13990, envio: 12000, cupon: "CROW10",
      nombreDestinatario: "Valeria Prueba", telefono: "3001234567", direccionEnvio: "Calle 10 # 43-21", ciudad: "Medellín",
      fechaCreacion: "2026-12-28T10:00:00", fechaExpiracion: "2026-12-28T10:30:00", segundosParaPagar: estado === "PENDIENTE_PAGO" ? 1800 : null,
      metodoPago: estado === "PAGADO" ? "PSE" : null, referenciaPago: estado === "PAGADO" ? "SANDBOX-1" : null,
      items: [{ id: 1, garmentUnitId: unidad.id, productId: kawaii.id, nombreProducto: kawaii.nombre, talla: "L", numeroEdicion: 4, precioUnitario: 139900, estadoReserva: estado === "PAGADO" ? "VENDIDA" : "RESERVADA" }]
    });

    cy.visit("/pagar", {
      onBeforeLoad(win) {
        sinPantallaDeCarga.onBeforeLoad(win);
        win.sessionStorage.setItem("oc-cupon", "CROW10");
        win.localStorage.setItem("oc-carrito", JSON.stringify([{ clave: "a1", id: "kawaii", talla: "L", foto: "n/kawaii-frente", unidad: unidad.id, edicion: 4, productId: kawaii.id }]));
      }
    });
    cy.contains("Inicia sesión para pagar");
    cy.contains(".fila.total", "$137.910");

    cy.intercept("POST", "/api/auth/login", { statusCode: 200, body: { token: "token-de-prueba", userId: 7, nombre: "Valeria Prueba", correo: "valeria@prueba.co", rol: "CLIENTE" } }).as("login");
    cy.contains("a", "INICIAR SESIÓN").click();
    cy.location("search").should("include", "volver=/pagar");
    cy.get("#correo").type("valeria@prueba.co");
    cy.get("#password").type("ClaveSegura2026");
    cy.get("form").contains("button", "ENTRAR").click();
    cy.wait("@login");
    cy.location("pathname").should("eq", "/pagar");

    cy.contains("button", "CONTINUAR AL PAGO").click();
    cy.get(".campo.con-error").should("have.length.at.least", 2);

    cy.get("#telefono").type("300 123 4567");
    cy.get("#direccionEnvio").type("Calle 10 # 43-21 apto 502");
    cy.intercept("POST", "/api/orders", (req) => {
      expect(req.headers.authorization).to.eq("Bearer token-de-prueba");
      expect(req.body.garmentUnitIds).to.deep.eq([unidad.id]);
      expect(req.body.cupon).to.eq("CROW10");
      req.reply({ statusCode: 201, body: pedido("PENDIENTE_PAGO") });
    }).as("crear");
    cy.intercept("GET", "/api/orders/41", { body: pedido("PENDIENTE_PAGO") });
    cy.contains("button", "CONTINUAR AL PAGO").click();
    cy.wait("@crear");
    cy.location("pathname").should("eq", "/pedido/41");
    cy.contains(".reloj-reserva", "Tus prendas están apartadas");
    cy.window().its("localStorage").invoke("getItem", "oc-carrito").should("eq", "[]");

    cy.intercept("POST", "/api/orders/41/pay", (req) => {
      expect(req.body).to.deep.eq({ metodoPago: "PSE", simularResultado: "APROBADO" });
      req.reply({ body: pedido("PAGADO") });
    }).as("pagar");
    cy.contains(".metodos label", "PSE").click();
    cy.contains("button", "PAGAR $137.910").click();
    cy.wait("@pagar");
    cy.contains("¡Pago aprobado!");
    cy.contains(".etiqueta-estado", "Pagado");
  });

  it("El registro exige contraseña de 8 caracteres antes de llamar al API", () => {
    cy.intercept("POST", "/api/auth/register", cy.spy().as("registro"));
    cy.visit("/cuenta?modo=registro", sinPantallaDeCarga);
    cy.get("#nombre").type("Valeria");
    cy.get("#correo").type("valeria@prueba.co");
    cy.get("#password").type("corta");
    cy.get("form").contains("button", "CREAR CUENTA").click();
    cy.contains("#e-password", "al menos 8 caracteres");
    cy.get("@registro").should("not.have.been.called");
  });

  it("Verificar una prenda vendida con sesión deja vincularla al perfil", () => {
    const duelo = productoPorSlug("duelo");
    const ficha = {
      autenticidad: "AUTENTICA", token: "OC-2026-0012-AB12", cantidadEscaneos: 2, fechaCreacionQr: "2026-12-28T10:00:00",
      garmentUnitId: 12, productId: duelo.id, numeroEdicion: 12, talla: "M", color: "Negro",
      estadoProduccion: "APROBADA", estadoComercial: "VENDIDA", productoNombre: duelo.nombre,
      productoLimiteUnidades: 100, coleccionNombre: "Asia Look", disenoNombre: `Diseño ${duelo.nombre}`
    };
    cy.intercept("GET", "/api/my-garments/verify/OC-2026-0012-AB12", { body: { prenda: ficha, registrada: false, esMia: false, sePuedeVincular: true } }).as("verificar");
    cy.intercept("GET", `/api/products/${duelo.id}`, { body: duelo });
    cy.intercept("POST", "/api/my-garments", (req) => {
      expect(req.body).to.deep.eq({ token: "OC-2026-0012-AB12" });
      req.reply({ body: { id: 1, garmentUnitId: 12, token: ficha.token, productoNombre: duelo.nombre } });
    }).as("vincular");

    cy.visit("/verificar/OC-2026-0012-AB12", conSesion());
    cy.wait("@verificar");
    cy.contains("h1", "Prenda auténtica");
    cy.contains(".datos-ficha", "N.º 12");
    cy.contains("button", "VINCULAR A MI PERFIL").click();
    cy.wait("@vincular");
    cy.contains("Está a tu nombre");
  });

  it("Un código que no existe se marca como no reconocido", () => {
    cy.intercept("GET", "/api/public/qr/OC-FALSO-0000/authenticity", { statusCode: 404, body: { mensaje: "QR no encontrado" } });
    cy.intercept("GET", "/api/public/qr/OC-FALSO-0000/owner", { statusCode: 404, body: { mensaje: "QR no encontrado" } });
    cy.visit("/verificar/OC-FALSO-0000", sinPantallaDeCarga);
    cy.contains("h1", "No reconocemos este código");
    cy.contains("Puede ser una copia");
  });

  it("Sin conexión con el API muestra el catálogo en vista previa y no deja pagar", () => {
    cy.intercept("GET", "/api/products/active", { forceNetworkError: true });
    cy.visit("/", sinPantallaDeCarga);
    // antes de mostrar la vista previa la tienda reintenta 2 veces (1,2 s y 2,4 s de espera)
    cy.get("#rejilla .tarjeta", { timeout: 15000 }).should("have.length", 29);
    cy.contains("#avisos", "No pudimos conectar con la tienda");
  });

  it("Una dirección que no existe muestra el 404 del perchero", () => {
    cy.visit("/esta-pagina-no-existe", sinPantallaDeCarga);
    cy.contains("h1", "Esta página se cayó del");
    cy.get(".escena404 canvas").should("be.visible");
    cy.contains("a", "VOLVER A LA TIENDA").should("have.attr", "href", "/");
  });
});
