/* Textos de la actividad de la cuenta: los usa la pestaña Seguridad y el PDF de "Descargar mis datos". */

export const EVENTOS = {
  LOGIN: "Inicio de sesión",
  LOGIN_GOOGLE: "Inicio de sesión con Google",
  LOGIN_FACEBOOK: "Inicio de sesión con Facebook",
  LOGIN_FALLIDO: "Contraseña equivocada",
  BLOQUEO: "Cuenta bloqueada 15 min por intentos",
  LOGIN_BLOQUEADO: "Intento durante el bloqueo",
  REGISTRO: "Cuenta creada",
  CORREO_VERIFICADO: "Correo confirmado",
  CORREO_CAMBIADO: "Correo corregido",
  VERIFICACION_REENVIADA: "Correo de confirmación reenviado",
  RECUPERAR_PEDIDO: "Pidió recuperar la contraseña",
  CLAVE_RESTABLECIDA: "Contraseña restablecida",
  CLAVE_CAMBIADA: "Cambio de contraseña",
  PERFIL_ACTUALIZADO: "Datos actualizados",
  SESIONES_CERRADAS: "Se cerraron las sesiones",
  DATOS_DESCARGADOS: "Descarga de sus datos",
};

/** Convierte el user-agent en algo legible, por ejemplo "Opera en Windows". */
export function navegador(ua) {
  if (!ua) return "";
  const n = /Edg\//.test(ua) ? "Edge" : /OPR\//.test(ua) ? "Opera" : /Chrome\//.test(ua) ? "Chrome" : /Firefox\//.test(ua) ? "Firefox" : /Safari\//.test(ua) ? "Safari" : "Navegador";
  const so = /iPhone|iPad/.test(ua) ? "iPhone" : /Android/.test(ua) ? "Android" : /Windows/.test(ua) ? "Windows" : /Mac OS/.test(ua) ? "Mac" : /Linux/.test(ua) ? "Linux" : "";
  return so ? `${n} en ${so}` : n;
}
