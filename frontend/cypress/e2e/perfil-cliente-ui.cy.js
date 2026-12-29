/**
 * Perfil del cliente (interfaz). El API se simula con cy.intercept: solo necesita `npm run dev`.
 * Mis datos, direcciones, sesiones, descarga de datos y eliminación de la cuenta.
 */
describe("Perfil del cliente", () => {
  const perfil = {
    id: 7, nombre: "Valeria Prueba", correo: "valeria@prueba.co", rol: "CLIENTE", telefono: null, fechaNacimiento: null,
    tipoDocumento: null, numeroDocumento: null, tallaSuperior: null, tallaInferior: null, novedadesCorreo: false,
    novedadesWhatsapp: false, fotoPerfil: null, fechaRegistro: "2026-12-01T10:00:00", claveLocal: true
  };
  const conSesion = {
    onBeforeLoad(win) {
      win.sessionStorage.setItem("oc-intro", "1");
      win.sessionStorage.setItem("oc-burbuja", "1");
      win.localStorage.setItem("oc-sesion", JSON.stringify({
        token: "token-de-prueba",
        usuario: { id: 7, nombre: perfil.nombre, correo: perfil.correo, rol: "CLIENTE" }
      }));
    }
  };

  beforeEach(() => {
    cy.intercept("GET", "/api/products*", []);
    cy.intercept("GET", "/api/public/stock", []);
    // la tienda revisa la sesión al abrir: si esta llamada llega al backend real responde 401 y cierra la sesión
    cy.intercept("GET", "/api/auth/me", { statusCode: 200, body: { correo: perfil.correo, rol: "CLIENTE" } });
    cy.intercept("GET", "/api/auth/social/config", { google: "", facebook: "", captcha: "" });
    cy.intercept("GET", "/api/auth/perfil", perfil).as("perfil");
    cy.intercept("GET", "/api/orders/my", []);
    cy.intercept("GET", "/api/my-garments", []);
    cy.intercept("GET", "/api/my-garments/scans", []);
  });

  it("guarda mis datos y valida el celular", () => {
    cy.intercept("PUT", "/api/auth/perfil", (req) => req.reply({ ...perfil, ...req.body })).as("guardar");
    cy.visit("/cuenta?ver=datos", conSesion);
    cy.get("#p-tel").type("abc");
    cy.contains("button", "GUARDAR CAMBIOS").click();
    cy.contains("Escribe un celular válido").should("be.visible");
    cy.get("#p-tel").clear().type("300 123 4567");
    cy.get("#p-ts").select("M");
    cy.contains("Quiero recibir por correo").click();
    cy.contains("button", "GUARDAR CAMBIOS").click();
    cy.wait("@guardar").its("request.body").should((b) => {
      expect(b.telefono).to.eq("300 123 4567");
      expect(b.tallaSuperior).to.eq("M");
      expect(b.novedadesCorreo).to.eq(true);
      expect(b).not.to.have.property("correo");
    });
    cy.contains("Guardamos tus datos").should("be.visible");
  });

  it("agrega una dirección y la muestra por defecto", () => {
    const lista = [];
    cy.intercept("GET", "/api/auth/perfil/direcciones", (req) => req.reply(lista));
    cy.intercept("POST", "/api/auth/perfil/direcciones", (req) => {
      const d = { ...req.body, id: 1, predeterminada: true };
      lista.push(d);
      req.reply(201, d);
    }).as("crear");
    cy.visit("/cuenta?ver=direcciones", conSesion);
    cy.contains("button", "AGREGAR DIRECCIÓN").click();
    cy.contains("button", "GUARDAR DIRECCIÓN").click();
    cy.contains("Ponle un nombre").should("be.visible");
    cy.get("#d-alias").type("Casa");
    cy.get("#d-destinatario").type("Valeria");
    cy.get("#d-telefono").type("3001234567");
    cy.get("#d-departamento").select("Antioquia");
    cy.get("#d-ciudad").type("Envigado");
    cy.get("#d-direccion").type("Calle 40 Sur # 30-10");
    cy.contains("button", "GUARDAR DIRECCIÓN").click();
    cy.wait("@crear");
    cy.get(".lista-direcciones li.principal").should("contain", "Envigado").and("contain", "Por defecto");
  });

  it("cierra las demás sesiones y muestra la actividad", () => {
    cy.intercept("GET", "/api/auth/perfil/actividad", [{ fecha: "2026-12-29T09:00:00", tipo: "LOGIN_FALLIDO", ip: "181.52.*.*", navegador: "Mozilla/5.0 (Windows NT 10.0) Chrome/130" }]);
    cy.intercept("POST", "/api/auth/perfil/sesiones/cerrar", { token: "token-nuevo", userId: 7, nombre: perfil.nombre, correo: perfil.correo, rol: "CLIENTE" }).as("cerrar");
    cy.visit("/cuenta?ver=seguridad", conSesion);
    cy.get(".lista-actividad li.alerta").should("contain", "Contraseña equivocada").and("contain", "Chrome en Windows");
    cy.contains("button", "CERRAR SESIÓN EN LOS DEMÁS DISPOSITIVOS").click();
    cy.wait("@cerrar");
    cy.window().then((w) => expect(JSON.parse(w.localStorage.getItem("oc-sesion")).token).to.eq("token-nuevo"));
  });

  it("elimina la cuenta solo con contraseña y la palabra ELIMINAR", () => {
    cy.intercept("POST", "/api/auth/perfil/eliminar", { mensaje: "Eliminamos tu cuenta" }).as("eliminar");
    cy.visit("/cuenta?ver=privacidad", conSesion);
    cy.contains("button", "QUIERO ELIMINAR MI CUENTA").click();
    cy.get("#el-clave").type("mi-clave-segura");
    cy.get("#el-palabra").type("borrar");
    cy.contains("button", "ELIMINAR MI CUENTA").click();
    cy.contains("Escribe ELIMINAR en mayúsculas").should("be.visible");
    cy.get("#el-palabra").clear().type("ELIMINAR");
    cy.contains("button", "ELIMINAR MI CUENTA").click();
    cy.wait("@eliminar").its("request.body").should("deep.include", { confirmacion: "mi-clave-segura", palabra: "ELIMINAR" });
    cy.contains("Eliminamos tu cuenta").should("be.visible");
    cy.window().then((w) => expect(w.localStorage.getItem("oc-sesion")).to.eq(null));
  });
});
