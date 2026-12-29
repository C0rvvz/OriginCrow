/* Bolsa de compras compartida entre la tienda (motor del prototipo) y las páginas React.
 * Cada ítem es una prenda única: { clave, id (slug), talla, color, foto, unidad (id de la prenda), edicion, productId } */
const CLAVE = "oc-carrito";
const CLAVE_CUPON = "oc-cupon";

export const ENVIO = 12000;
export const ENVIO_GRATIS_DESDE = 250000;
export const CUPONES = { CROW10: 10 };
export const MAXIMO_PRENDAS = 5;

export function leerCarrito() {
  try {
    const lista = JSON.parse(localStorage.getItem(CLAVE) || "[]");
    return Array.isArray(lista) ? lista.filter((i) => i && i.id && !i.pendiente) : [];
  } catch {
    return [];
  }
}

export function guardarCarrito(items) {
  try { localStorage.setItem(CLAVE, JSON.stringify(items)); } catch { /* nada */ }
}

export function vaciarCarrito() {
  guardarCarrito([]);
  try { sessionStorage.removeItem(CLAVE_CUPON); } catch { /* nada */ }
}

export function leerCupon() {
  try {
    const c = sessionStorage.getItem(CLAVE_CUPON);
    return c && CUPONES[c] ? c : null;
  } catch {
    return null;
  }
}

/** Mismo cálculo que la bolsa y que sales-service: subtotal − cupón + envío (gratis desde $250.000). */
export function calcularTotales(subtotal, cupon) {
  const descuento = cupon && CUPONES[cupon] ? Math.round((subtotal * CUPONES[cupon]) / 100) : 0;
  const envio = subtotal >= ENVIO_GRATIS_DESDE || subtotal === 0 ? 0 : ENVIO;
  return { subtotal, descuento, envio, total: subtotal - descuento + envio };
}
