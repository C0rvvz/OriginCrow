import apiClient, { mensajeDeError } from "../api/apiClient";

/* Llamadas del panel al API Gateway (con el token del personal). */

export const leer = (ruta, config) => apiClient.get(ruta, config).then((r) => r.data);
export const crear = (ruta, cuerpo) => apiClient.post(ruta, cuerpo).then((r) => r.data);
export const cambiar = (ruta, cuerpo) => apiClient.patch(ruta, cuerpo).then((r) => r.data);
export const reemplazar = (ruta, cuerpo) => apiClient.put(ruta, cuerpo).then((r) => r.data);
export const borrar = (ruta) => apiClient.delete(ruta).then((r) => r.data);
export { mensajeDeError };

/** Convierte una imagen (data URL) a PNG si el servidor no acepta su formato (ej. SVG o GIF). */
async function aFormatoAceptado(dataUrl) {
  if (/^data:image\/(png|jpeg|webp)/.test(dataUrl)) return dataUrl;
  const img = await new Promise((ok, mal) => { const i = new Image(); i.onload = () => ok(i); i.onerror = mal; i.src = dataUrl; });
  const c = document.createElement("canvas");
  c.width = img.naturalWidth || 1200;
  c.height = img.naturalHeight || 1200;
  c.getContext("2d").drawImage(img, 0, 0, c.width, c.height);
  return c.toDataURL("image/png");
}

/** Sube una imagen al servidor y devuelve su dirección (/api/files/...). Acepta data URL, Blob o File. */
export async function subirImagen(origen) {
  let blob = origen;
  if (typeof origen === "string") {
    const dataUrl = await aFormatoAceptado(origen);
    blob = await (await fetch(dataUrl)).blob();
  }
  if (blob.size > 8 * 1024 * 1024) throw new Error("La imagen pesa más de 8 MB");
  const formulario = new FormData();
  const ext = blob.type === "image/jpeg" ? "jpg" : blob.type === "image/webp" ? "webp" : "png";
  formulario.append("archivo", blob, `imagen.${ext}`);
  const r = await apiClient.post("/api/files", formulario, { timeout: 60000 });
  return r.data.url;
}

/** Ejecuta tareas de a pocas y avisa el avance. Devuelve cuántas salieron bien y los errores. */
export async function enLote(lista, tarea, { simultaneas = 3, alAvanzar } = {}) {
  let i = 0, hechas = 0;
  const errores = [];
  const trabajador = async () => {
    while (i < lista.length) {
      const k = i++;
      try { await tarea(lista[k], k); } catch (e) { errores.push({ item: lista[k], mensaje: mensajeDeError(e, e.message) }); }
      hechas++;
      alAvanzar && alAvanzar(hechas, lista.length);
    }
  };
  await Promise.all(Array.from({ length: Math.min(simultaneas, lista.length) }, trabajador));
  return { ok: lista.length - errores.length, errores };
}

/** Roles del personal y qué puede hacer cada uno (igual que las reglas del API Gateway). */
export const PUEDE = {
  disenar: ["ADMINISTRADOR", "PRODUCCION"],
  aprobarDiseno: ["ADMINISTRADOR"],
  editarProductos: ["ADMINISTRADOR"],
  producir: ["ADMINISTRADOR", "PRODUCCION"],
  calidad: ["ADMINISTRADOR", "CALIDAD"],
  verProduccion: ["ADMINISTRADOR", "PRODUCCION", "CALIDAD"],
  moverInventario: ["ADMINISTRADOR", "PRODUCCION", "TIENDA_FISICA"],
  pedidos: ["ADMINISTRADOR", "TIENDA_FISICA"],
  usuarios: ["ADMINISTRADOR"],
  reportes: ["ADMINISTRADOR"],
};
export const puede = (usuario, accion) => !!usuario && PUEDE[accion].includes(usuario.rol);

export const ROLES = [
  ["ADMINISTRADOR", "Administrador"],
  ["PRODUCCION", "Producción"],
  ["CALIDAD", "Calidad"],
  ["TIENDA_FISICA", "Tienda física"],
  ["CLIENTE", "Cliente"],
];
export const nombreRol = (r) => (ROLES.find(([v]) => v === r) || [r, r])[1];

export const CATEGORIAS = ["Camisetas", "Buzos", "Chaquetas", "Headwear"];
export const UBICACIONES = [
  ["BODEGA", "Bodega"],
  ["VENTA_ONLINE", "Tienda online"],
  ["TIENDA_FISICA", "Tienda física"],
  ["PRODUCCION", "Producción"],
  ["CLIENTE", "Cliente"],
];
export const nombreUbicacion = (u) => (UBICACIONES.find(([v]) => v === u) || [u, u])[1];

/** Texto y color de los estados que aparecen en el panel. */
export const ESTADOS = {
  BORRADOR: ["Borrador", ""], EN_REVISION: ["En revisión", "aviso"], APROBADO: ["Aprobado", "ok"], ACTIVO: ["Aprobado", "ok"], ARCHIVADO: ["Archivado", "mal"],
  CREADA: ["Creada", ""], EN_PRODUCCION: ["En producción", "info"], EN_CALIDAD: ["En calidad", "aviso"], APROBADA: ["Aprobada", "ok"], RECHAZADA: ["Rechazada", "mal"],
  NO_DISPONIBLE: ["No disponible", ""], DISPONIBLE: ["Disponible", "ok"], RESERVADA: ["Reservada", "aviso"], VENDIDA: ["Vendida", "info"], ENTREGADA: ["Entregada", "oro"],
  PENDIENTE_PAGO: ["Pendiente de pago", "aviso"], PAGADO: ["Pagado", "ok"], ENVIADO: ["Enviado", "info"], ENTREGADO: ["Entregado", "oro"], CANCELADO: ["Cancelado", "mal"],
  INACTIVO: ["Inactivo", "mal"],
};
