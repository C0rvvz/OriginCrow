import axios from "axios";
import { leerSesion, cerrarSesionLocal } from "../lib/sesion";
import { empezarCarga } from "../lib/cargando";

/**
 * Cliente del API Gateway.
 * Sin VITE_API_URL las llamadas van a /api del mismo origen (Vite las reenvía al gateway).
 */
const apiClient = axios.create({
  baseURL: import.meta.env.VITE_API_URL || "",
  timeout: 12000,
});

apiClient.interceptors.request.use((config) => {
  // la barra de carga de arriba: las peticiones de fondo pueden pedir { sinBarra: true }
  if (!config.sinBarra) config._finCarga = empezarCarga();
  const sesion = leerSesion();
  if (sesion?.token) {
    config.headers = config.headers || {};
    config.headers.Authorization = `Bearer ${sesion.token}`;
  }
  return config;
});

apiClient.interceptors.response.use(
  (respuesta) => { respuesta.config?._finCarga?.(); return respuesta; },
  (error) => {
    error.config?._finCarga?.();
    // Token vencido o inválido: se cierra la sesión local para pedir login de nuevo
    if (error.response?.status === 401 && leerSesion()) {
      // el panel avisa por qué se cerró (otra sesión, cierre por un administrador o cambio de contraseña)
      try { if (location.pathname.startsWith("/admin")) sessionStorage.setItem("oc-motivo-salida", "sesion"); } catch { /* nada */ }
      cerrarSesionLocal();
    }
    return Promise.reject(error);
  }
);

/** Mensaje en español para mostrar al usuario a partir de un error de axios. */
export function mensajeDeError(error, porDefecto = "Algo salió mal. Inténtalo de nuevo.") {
  if (!error) return porDefecto;
  if (error.response) {
    const datos = error.response.data;
    if (datos && typeof datos === "object") {
      if (datos.mensaje) return datos.mensaje;
      if (datos.message) return datos.message;
      if (datos.errores && typeof datos.errores === "object") return Object.values(datos.errores).join(" · ");
    }
    if (error.response.status === 401) return "Tu sesión se cerró. Vuelve a iniciar sesión.";
    if (error.response.status === 403) return "Tu cuenta no tiene permiso para hacer esto.";
    if (error.response.status >= 500) return "El servidor tuvo un problema. Inténtalo en un momento.";
    return porDefecto;
  }
  if (error.code === "ECONNABORTED") return "El servidor tardó demasiado en responder.";
  if (error.request) return "No pudimos conectarnos con la tienda. Revisa que el servidor esté encendido.";
  return porDefecto;
}

export default apiClient;
