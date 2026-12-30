import apiClient from "./apiClient";
import { PRODUCTOS, VENDIDOS } from "../data/catalogo";

/* Datos de la tienda: une el catálogo de presentación (fotos y textos) con el API
 * (precio, descuento, sello y stock real de cada prenda numerada). */

const TIEMPO_CATALOGO = 8000;

/** Escapa texto que viene del API antes de que el motor lo ponga en el HTML. */
export function escaparHtml(valor) {
  return String(valor ?? "").replace(/[&<>"']/g, (c) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));
}

const normalizarTalla = (t) => String(t || "").normalize("NFD").replace(/[\u0300-\u036f]/g, "").trim().toUpperCase();
const porSlug = new Map(PRODUCTOS.map((p) => [p.id, p]));

function leerMedia(texto) {
  if (!texto) return {};
  try {
    const m = JSON.parse(texto);
    return m && typeof m === "object" ? m : {};
  } catch {
    return {};
  }
}

/** Convierte el stock del API ({tallas:[{talla, unidades}]}) en {talla: [unidades]} con las tallas del catálogo. */
export function unidadesPorTalla(stockProducto, tallasCatalogo = {}) {
  const claves = Object.keys(tallasCatalogo);
  const resultado = {};
  claves.forEach((t) => { resultado[t] = []; });
  (stockProducto?.tallas || []).forEach(({ talla, unidades }) => {
    const clave = claves.find((t) => normalizarTalla(t) === normalizarTalla(talla)) || talla;
    resultado[clave] = (resultado[clave] || []).concat(unidades || []);
  });
  return resultado;
}

/** Arma el producto que entiende el motor de la tienda a partir del API y del catálogo local. */
export function combinarProducto(api, stockProducto) {
  const local = porSlug.get(api.slug) || {};
  const media = leerMedia(api.media);
  const unidades = unidadesPorTalla(stockProducto, local.tallas || {});
  const tallas = Object.fromEntries(Object.entries(unidades).map(([t, us]) => [t, us.length]));
  const disponibles = Object.values(tallas).reduce((a, b) => a + b, 0);
  const precio = Number(api.precio);
  const antes = api.precioAnterior != null && Number(api.precioAnterior) > precio ? Number(api.precioAnterior) : undefined;

  let sello = api.sello ? escaparHtml(api.sello) : undefined;
  let selloClase = api.selloTipo || undefined;
  if (!sello && local.edicion && disponibles > 0 && disponibles <= 20) { sello = `Quedan ${disponibles}`; selloClase = "rojo"; }
  if (disponibles === 0) { sello = "Agotada"; selloClase = undefined; }

  const fotos = Array.isArray(media.fotos) && media.fotos.length ? media.fotos : local.fotos || ["n/" + api.slug + "-frente"];

  return {
    ...local,
    ...(media.colgada ? { colgada: media.colgada, colgadaAtras: media.colgadaAtras } : {}),
    ...(Array.isArray(media.detalles) ? { detalles: media.detalles } : {}),
    id: api.slug,
    productId: api.id,
    nombre: escaparHtml(api.nombre),
    cat: api.categoria || local.cat || "Camisetas",
    precio,
    antes,
    fotos,
    nota: api.descripcion ? escaparHtml(api.descripcion) : local.nota,
    sello,
    selloClase,
    edicion: local.edicion ? [api.limiteUnidades || local.edicion[0], disponibles] : undefined,
    tallas,
    unidades,
    orden: api.orden,
  };
}

const ordenar = (lista) => {
  const pos = (p) => (p.orden != null ? p.orden : 1000 + (VENDIDOS.indexOf(p.id) + 1 || 999));
  return [...lista].sort((a, b) => pos(a) - pos(b));
};

/**
 * Carga el catálogo. Si el API no responde o aún no tiene prendas cargadas,
 * devuelve el catálogo local en modo vista previa (sin compras).
 */
/** Pide productos y stock; si la conexión falla (túnel lento, red móvil), lo intenta dos veces más. */
async function pedirCatalogo(intento = 0) {
  try {
    return await Promise.all([
      apiClient.get("/api/products/active", { timeout: TIEMPO_CATALOGO }),
      apiClient.get("/api/public/stock", { timeout: TIEMPO_CATALOGO }),
    ]);
  } catch (error) {
    const sinRespuesta = !error.response || error.response.status >= 500 || error.response.status === 429;
    if (intento >= 2 || !sinRespuesta) throw error;
    await new Promise((ok) => setTimeout(ok, 1200 * (intento + 1)));
    return pedirCatalogo(intento + 1);
  }
}

export async function cargarCatalogo() {
  try {
    const [productos, stock] = await pedirCatalogo();
    const stockPorId = new Map((stock.data || []).map((s) => [s.productId, s]));
    const lista = (productos.data || [])
      .filter((p) => p.slug)
      .map((p) => combinarProducto(p, stockPorId.get(p.id)));
    if (!lista.length) {
      return { productos: PRODUCTOS.map((p) => ({ ...p, tallas: { ...p.tallas } })), enVivo: false, motivo: "vacio" };
    }
    return { productos: ordenar(lista), enVivo: true };
  } catch {
    return { productos: PRODUCTOS.map((p) => ({ ...p, tallas: { ...p.tallas } })), enVivo: false, motivo: "sin-conexion" };
  }
}

/**
 * Aparta en la bolsa una prenda numerada de esa talla: consulta el stock al momento
 * y escoge una que no esté ya en la bolsa. La reserva real ocurre al crear el pedido.
 */
export async function apartarUnidad(producto, talla, ocupadas) {
  let unidades = producto.unidades?.[talla] || [];
  try {
    const r = await apiClient.get(`/api/public/stock/product/${producto.productId}`, { timeout: 6000 });
    const frescas = unidadesPorTalla(r.data, producto.tallas);
    producto.unidades = frescas;
    unidades = frescas[talla] || [];
  } catch {
    // sin conexión: se usa lo último que se sabía; el pedido lo valida de todas formas
  }
  return unidades.find((u) => !ocupadas.includes(u.id)) || null;
}

/** Verifica un código QR desde la sección de la tienda. Con sesión de cliente, queda en su historial. */
export async function verificarQr(codigo, conSesion) {
  try {
    if (conSesion) {
      const r = await apiClient.get(`/api/my-garments/verify/${encodeURIComponent(codigo)}`);
      return { estado: "AUTENTICA", datos: r.data.prenda, propiedad: r.data };
    }
    const r = await apiClient.get(`/api/public/qr/${encodeURIComponent(codigo)}/authenticity`);
    return { estado: "AUTENTICA", datos: r.data };
  } catch (error) {
    const s = error.response?.status;
    if (s === 404) return { estado: "NO_ENCONTRADO" };
    if (s === 400) return { estado: "INACTIVO" };
    return { estado: "ERROR" };
  }
}

/** Productos del API por id (para mostrar fotos en pedidos y prendas). */
export async function productosPorId() {
  try {
    const r = await apiClient.get("/api/products");
    return new Map((r.data || []).map((p) => [p.id, p]));
  } catch {
    return new Map();
  }
}

/** Mientras no se sabe qué foto va (o no llegó): bloque gris con destello, no el dibujo del cuervo. */
export const FOTO_ESPERA = "/img/espera.svg";

/** Dirección de una foto: nombre del catálogo (n/duelo-frente) o imagen subida desde el panel (/api/files/...). */
export function rutaFoto(nombre) {
  if (!nombre) return FOTO_ESPERA;
  return nombre.startsWith("/") || nombre.startsWith("data:") || /^https?:\/\//.test(nombre) ? nombre : `/img/${nombre}.webp`;
}

/** Foto principal de una prenda a partir de su slug (o del media del API). */
export function fotoDe(slug, mediaTexto) {
  const media = leerMedia(mediaTexto);
  if (Array.isArray(media.fotos) && media.fotos[0]) return rutaFoto(media.fotos[0]);
  const local = porSlug.get(slug);
  return local ? rutaFoto(local.fotos[0]) : FOTO_ESPERA;
}
