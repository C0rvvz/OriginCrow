/* Correo de la cuenta que espera confirmación. Se guarda en sessionStorage (no en la URL)
   para que la pantalla "Verifica tu correo" sobreviva a una recarga sin exponer el correo. */
const CLAVE = "oc-verificar-correo";

export function guardarPendiente(correo) {
  try { sessionStorage.setItem(CLAVE, correo); } catch { /* modo privado */ }
}

export function leerPendiente() {
  try { return sessionStorage.getItem(CLAVE) || ""; } catch { return ""; }
}

export function borrarPendiente() {
  try { sessionStorage.removeItem(CLAVE); } catch { /* modo privado */ }
}

/** true si el error del login es "correo sin confirmar" (403 con codigo CORREO_SIN_VERIFICAR). */
export const esSinVerificar = (err) => err?.response?.status === 403 && err.response.data?.codigo === "CORREO_SIN_VERIFICAR";

/** true si el servidor rechazó la verificación anti-robots. */
export const esCaptcha = (err) => err?.response?.data?.codigo === "CAPTCHA";
