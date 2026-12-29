/* Sesión del cliente guardada en el navegador (token JWT del API Gateway y datos básicos). */
const CLAVE = "oc-sesion";
const oyentes = new Set();

export function leerSesion() {
  try {
    const s = JSON.parse(localStorage.getItem(CLAVE) || "null");
    return s && s.token ? s : null;
  } catch {
    return null;
  }
}

export function guardarSesion(respuestaAuth) {
  const sesion = {
    token: respuestaAuth.token,
    usuario: {
      id: respuestaAuth.userId,
      nombre: respuestaAuth.nombre,
      correo: respuestaAuth.correo,
      rol: respuestaAuth.rol,
    },
  };
  try { localStorage.setItem(CLAVE, JSON.stringify(sesion)); } catch { /* modo privado */ }
  oyentes.forEach((f) => f(sesion));
  return sesion;
}

export function cerrarSesionLocal() {
  try { localStorage.removeItem(CLAVE); } catch { /* nada */ }
  oyentes.forEach((f) => f(null));
}

export function alCambiarSesion(f) {
  oyentes.add(f);
  return () => oyentes.delete(f);
}
