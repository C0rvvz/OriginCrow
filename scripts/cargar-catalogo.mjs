#!/usr/bin/env node
/**
 * Carga las prendas reales de Origin Crow en el backend, por el flujo real:
 * colecciones → diseños → productos → prendas numeradas por talla → producción →
 * control de calidad → QR → inventario (DISPONIBLE en VENTA_ONLINE).
 *
 * Uso (con el backend encendido):
 *   node scripts/cargar-catalogo.mjs              carga lo que falte
 *   node scripts/cargar-catalogo.mjs --actualizar además actualiza precio, descuento y fotos
 *
 * Toma ADMIN_EMAIL y ADMIN_PASSWORD de las variables de entorno o del archivo .env
 * de la raíz del proyecto. API_URL cambia la dirección del gateway (por defecto http://localhost:8080).
 * Se puede correr varias veces: lo que ya existe no se repite (se reconoce por el slug).
 */
import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";
import { PRODUCTOS, NUEVO, VENDIDOS, COLECCIONES, coleccionDe } from "../frontend/src/data/catalogo.js";

const RAIZ = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const ACTUALIZAR = process.argv.includes("--actualizar");

// ---------- configuración ----------
function leerEnv(archivo) {
  if (!fs.existsSync(archivo)) return {};
  const datos = {};
  for (const linea of fs.readFileSync(archivo, "utf8").split(/\r?\n/)) {
    const m = linea.match(/^\s*([A-Z0-9_]+)\s*=\s*(.*)\s*$/);
    if (!m || linea.trim().startsWith("#")) continue;
    datos[m[1]] = m[2].replace(/^(['"])(.*)\1$/, "$2");
  }
  return datos;
}
const env = { ...leerEnv(path.join(RAIZ, ".env")), ...process.env };
const API = (env.API_URL || "http://localhost:8080").replace(/\/$/, "");
const CORREO = env.ADMIN_EMAIL;
const CLAVE = env.ADMIN_PASSWORD;
if (!CORREO || !CLAVE) {
  console.error("Falta ADMIN_EMAIL o ADMIN_PASSWORD (en el .env de la raíz o como variables de entorno).");
  process.exit(1);
}

const LIMITE_COLECCION = 500;
const LIMITE_POR_CATEGORIA = { Camisetas: 100, Buzos: 60, Chaquetas: 50, Headwear: 30 };
const DESCRIPCION_COLECCION = {
  "Racing Division": "Chaquetas, hoodies y jerseys con espíritu de pista.",
  "Asia Look": "Gráficos y letras japonesas, lavados y jerseys.",
  "Gótica": "Letras góticas, negros lavados y bordados.",
  Origen: "La primera colección: cuervos en la calle.",
};
const COLORES = ["Rojo", "Azul", "Hueso", "Beige", "Verde", "Gris", "Vino", "Negro"];

// ---------- cliente HTTP ----------
let token = null;
let adminId = 1;

async function api(metodo, ruta, cuerpo, { permitir404 = false } = {}) {
  for (let intento = 1; ; intento++) {
    let r;
    try {
      r = await fetch(API + ruta, {
        method: metodo,
        headers: { "Content-Type": "application/json", ...(token ? { Authorization: `Bearer ${token}` } : {}) },
        body: cuerpo === undefined ? undefined : JSON.stringify(cuerpo),
      });
    } catch (e) {
      if (intento < 3) { await esperar(800 * intento); continue; }
      throw new Error(`No se pudo conectar con ${API}${ruta}: ${e.message}. ¿Está encendido el backend?`);
    }
    if (r.status === 404 && permitir404) return null;
    const texto = await r.text();
    let datos = null;
    try { datos = texto ? JSON.parse(texto) : null; } catch { datos = texto; }
    if (r.ok) return datos;
    if (r.status >= 500 && intento < 3) { await esperar(800 * intento); continue; }
    const mensaje = datos && typeof datos === "object" ? (datos.mensaje || datos.message || JSON.stringify(datos)) : texto;
    const error = new Error(`${metodo} ${ruta} → ${r.status}: ${mensaje}`);
    error.status = r.status;
    throw error;
  }
}
const esperar = (ms) => new Promise((ok) => setTimeout(ok, ms));

async function enParalelo(lista, cuantos, fn) {
  let i = 0;
  const trabajadores = Array.from({ length: Math.min(cuantos, lista.length) }, async () => {
    while (i < lista.length) { const k = i++; await fn(lista[k], k); }
  });
  await Promise.all(trabajadores);
}

// ---------- pasos ----------
async function iniciarSesion() {
  const r = await api("POST", "/api/auth/login", { correo: CORREO, password: CLAVE });
  token = r.token;
  adminId = r.userId || 1;
  if (r.rol !== "ADMINISTRADOR") throw new Error(`La cuenta ${CORREO} no es administradora (rol ${r.rol}).`);
  console.log(`Sesión iniciada como ${r.nombre}.`);
}

async function asegurarColecciones() {
  const existentes = await api("GET", "/api/collections");
  const porNombre = new Map(existentes.map((c) => [c.nombre, c]));
  for (const nombre of Object.keys(COLECCIONES)) {
    if (porNombre.has(nombre)) continue;
    const c = await api("POST", "/api/collections", {
      nombre,
      descripcion: DESCRIPCION_COLECCION[nombre] || "Colección Origin Crow",
      fechaLanzamiento: "2026-12-01T00:00:00",
      limiteUnidades: LIMITE_COLECCION,
    });
    porNombre.set(nombre, c);
    console.log(`  + colección ${nombre}`);
  }
  return porNombre;
}

const colorDe = (p) => COLORES.find((c) => p.nombre.includes(c)) || "Negro";
const limiteDe = (p) => {
  const unidades = Object.values(p.tallas).reduce((a, b) => a + b, 0);
  return Math.max(p.edicion?.[0] || LIMITE_POR_CATEGORIA[p.cat] || 50, unidades);
};
const mediaDe = (p) => JSON.stringify({
  fotos: p.fotos,
  ...(p.colgada ? { colgada: p.colgada, colgadaAtras: p.colgadaAtras } : {}),
  ...(p.detalles ? { detalles: p.detalles } : {}),
});
const selloDe = (p) => (p.sello && !/^Quedan/i.test(p.sello) ? p.sello : null);
const ordenDe = (p) => { const i = VENDIDOS.indexOf(p.id); return i >= 0 ? i + 1 : 100; };

async function asegurarDiseno(p, coleccion) {
  const nombre = `Diseño ${p.nombre}`;
  const disenos = await api("GET", `/api/designs/collection/${coleccion.id}`);
  const ya = disenos.find((d) => d.nombre === nombre);
  if (ya) return ya;
  return api("POST", "/api/designs", {
    nombre,
    descripcion: p.nota || `${p.cat} Origin Crow`,
    imagenUrl: `/img/${p.fotos[0]}.webp`,
    colorPrincipal: colorDe(p),
    collectionId: coleccion.id,
  });
}

async function asegurarProducto(p, colecciones, resumen) {
  const coleccion = colecciones.get(coleccionDe(p.id));
  let producto = await api("GET", `/api/products/slug/${p.id}`, undefined, { permitir404: true });
  if (!producto) {
    const diseno = await asegurarDiseno(p, coleccion);
    producto = await api("POST", "/api/products", {
      nombre: p.nombre,
      descripcion: p.nota || `${p.cat} Origin Crow`,
      categoria: p.cat,
      precio: p.precio,
      limiteUnidades: limiteDe(p),
      collectionId: coleccion.id,
      designId: diseno.id,
      slug: p.id,
      precioAnterior: p.antes || null,
      sello: selloDe(p),
      selloTipo: selloDe(p) ? p.selloClase || null : null,
      media: mediaDe(p),
      destacado: NUEVO.includes(p.id),
      orden: ordenDe(p),
    });
    resumen.productosNuevos++;
    console.log(`  + ${p.nombre}`);
  } else if (ACTUALIZAR) {
    producto = await api("PATCH", `/api/products/${producto.id}`, {
      precio: p.precio,
      precioAnterior: p.antes || null,
      quitarDescuento: !p.antes,
      sello: selloDe(p) || "",
      selloTipo: selloDe(p) ? p.selloClase || "" : "",
      media: mediaDe(p),
      destacado: NUEVO.includes(p.id),
      orden: ordenDe(p),
    });
    resumen.productosActualizados++;
  }
  return { producto, coleccion };
}

/** Lleva una prenda desde donde esté hasta DISPONIBLE en la tienda online, con su QR. */
async function completarUnidad(u, resumen) {
  if (u.estadoProduccion === "CREADA" || u.estadoProduccion === "EN_PRODUCCION" || u.estadoProduccion === "RECHAZADA") {
    let pasos = await api("GET", `/api/production-steps/garment-unit/${u.id}`);
    if (!pasos.some((s) => s.estado !== "COMPLETADO") || u.estadoProduccion === "RECHAZADA") {
      const paso = await api("POST", "/api/production-steps", {
        garmentUnitId: u.id, nombrePaso: "CONFECCION_Y_ESTAMPADO", observacion: "Carga inicial del catálogo", responsableId: adminId,
      });
      pasos = [paso];
    }
    for (const paso of pasos.filter((s) => s.estado !== "COMPLETADO")) {
      await api("PATCH", `/api/production-steps/${paso.id}/complete`, { observacion: "Listo", responsableId: adminId });
    }
    await api("POST", `/api/production-steps/garment-unit/${u.id}/finish`);
    u.estadoProduccion = "EN_CALIDAD";
  }
  if (u.estadoProduccion === "EN_CALIDAD") {
    await api("POST", "/api/quality-reviews", {
      garmentUnitId: u.id, tallaCorrecta: true, colorCorrecto: true, disenoCorrecto: true,
      estampadoCorrecto: true, acabadoCorrecto: true, qrFunciona: true,
    });
    u.estadoProduccion = "APROBADA";
  }
  const qr = await api("GET", `/api/qr-tokens/garment-unit/${u.id}`, undefined, { permitir404: true })
    || await api("POST", "/api/qr-tokens", { garmentUnitId: u.id }).catch(async (e) => {
      if (e.status === 400) return api("GET", `/api/qr-tokens/garment-unit/${u.id}`);
      throw e;
    });
  if (u.estadoProduccion === "APROBADA" && u.estadoComercial === "NO_DISPONIBLE") {
    await api("POST", "/api/inventory-movements", {
      garmentUnitId: u.id, tipoMovimiento: "TRASLADO", ubicacionOrigen: u.ubicacionActual || "BODEGA",
      ubicacionDestino: "VENTA_ONLINE", estadoInventario: "DISPONIBLE", observacion: "Publicada en la tienda online",
    });
    resumen.unidadesListas++;
  }
  if (resumen.ejemplos.length < 5 && qr?.token) resumen.ejemplos.push(qr.token);
}

async function asegurarUnidades(p, producto, coleccion, siguienteEdicion, resumen) {
  const existentes = await api("GET", `/api/garment-units/product/${producto.id}`);
  const nuevas = [];
  for (const [talla, cantidad] of Object.entries(p.tallas)) {
    const ya = existentes.filter((u) => u.talla === talla).length;
    for (let k = ya; k < cantidad; k++) nuevas.push(talla);
  }
  const creadas = [];
  for (const talla of nuevas) {
    const u = await api("POST", "/api/garment-units", {
      productId: producto.id, collectionId: coleccion.id, designId: producto.designId,
      numeroEdicion: siguienteEdicion(coleccion.id), talla, color: colorDe(p), ubicacionActual: "BODEGA",
    });
    creadas.push(u);
    resumen.unidadesNuevas++;
  }
  const pendientes = [...existentes, ...creadas].filter((u) => !(u.estadoProduccion === "APROBADA" && u.estadoComercial !== "NO_DISPONIBLE"));
  await enParalelo(pendientes, 3, (u) => completarUnidad(u, resumen));
}

async function main() {
  console.log(`Cargando el catálogo en ${API}${ACTUALIZAR ? " (actualizando precios y fotos)" : ""}…`);
  await iniciarSesion();
  const colecciones = await asegurarColecciones();

  // número de edición: único dentro de cada colección
  const maximos = new Map();
  for (const c of colecciones.values()) {
    const unidades = await api("GET", `/api/garment-units/collection/${c.id}`);
    maximos.set(c.id, unidades.reduce((m, u) => Math.max(m, u.numeroEdicion || 0), 0));
  }
  const siguienteEdicion = (id) => { const n = maximos.get(id) + 1; maximos.set(id, n); return n; };

  const resumen = { productosNuevos: 0, productosActualizados: 0, unidadesNuevas: 0, unidadesListas: 0, ejemplos: [] };
  for (const p of PRODUCTOS) {
    const { producto, coleccion } = await asegurarProducto(p, colecciones, resumen);
    await asegurarUnidades(p, producto, coleccion, siguienteEdicion, resumen);
  }

  const stock = await api("GET", "/api/public/stock");
  const disponibles = stock.reduce((s, x) => s + x.disponibles, 0);
  console.log("\nListo.");
  console.log(`  Productos nuevos: ${resumen.productosNuevos}${ACTUALIZAR ? ` · actualizados: ${resumen.productosActualizados}` : ""}`);
  console.log(`  Prendas creadas: ${resumen.unidadesNuevas} · publicadas en la tienda: ${resumen.unidadesListas}`);
  console.log(`  Prendas disponibles ahora: ${disponibles} en ${stock.length} productos`);
  if (resumen.ejemplos.length) console.log(`  Códigos QR para probar /verificar: ${resumen.ejemplos.join(", ")}`);
}

main().catch((e) => {
  console.error("\nNo se pudo terminar la carga:", e.message);
  console.error("Puedes volver a correr el script: continúa donde quedó.");
  process.exit(1);
});
